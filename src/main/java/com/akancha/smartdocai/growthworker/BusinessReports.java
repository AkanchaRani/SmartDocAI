package com.akancha.smartdocai.growthworker;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.time.temporal.ChronoUnit;
import java.util.*;
import static com.akancha.smartdocai.growthworker.GrowthDtos.*;

@Service
@Transactional(readOnly = true)
class BusinessReports {
    enum Kind { SALES, RETENTION, INVENTORY, GOAL, WORKER, MONTHLY }
    enum Group { DAILY, WEEKLY, MONTHLY }
    record Point(String label, BigDecimal value) {}
    record Chart(String title, String unit, List<Point> points) {}
    record Table(String title, List<String> headers, List<List<String>> rows) {}
    record Report(String store, LocalDate from, LocalDate to, LocalDate recordsThrough, Instant generated,
                  Kind kind, List<Chart> charts, List<Table> tables, List<String> notes) {}
    private final GrowthAnalysisService analysis;
    private final WorkerEvents events;
    BusinessReports(GrowthAnalysisService analysis, WorkerEvents events) {
        this.analysis = analysis; this.events = events;
    }

    Report report(long business, LocalDate from, LocalDate to, Kind kind, Group group) {
        var s = analysis.snapshot(business); // checks ownership before reading any data
        if (from == null || to == null || from.isAfter(to) || ChronoUnit.DAYS.between(from,to)>365)
            throw new IllegalArgumentException("Choose an inclusive period of at most 366 days.");
        var history = s.transactions();
        var receipts = history.stream().filter(p -> between(p.purchasedOn(),from,to)).toList();
        var charts = new ArrayList<Chart>();
        var tables = new ArrayList<Table>();
        var notes = new ArrayList<String>();
        notes.add("Synthetic store records. AI Worker actions are simulated; no messages were sent.");
        notes.add("Sales use recorded receipt totals, not profit or estimated growth. Records through "+s.overview().profile().dataAsOf()+".");
        if (kind == Kind.SALES || kind == Kind.MONTHLY) {
            Map<LocalDate,BigDecimal> totals = new TreeMap<>();
            Map<LocalDate,Set<Long>> buyers = new TreeMap<>();
            for (LocalDate d=from; !d.isAfter(to); d=d.plusDays(1)) {
                totals.putIfAbsent(bucket(d,group),BigDecimal.ZERO);
                buyers.putIfAbsent(bucket(d,group),new HashSet<>());
            }
            for (var p:receipts) {
                LocalDate key=bucket(p.purchasedOn(),group);
                totals.merge(key,p.total(),BigDecimal::add); buyers.get(key).add(p.customerId());
            }
            String grouping=group.name().toLowerCase(Locale.ROOT);
            charts.add(new Chart("Sales trend ("+grouping+")","INR",totals.entrySet().stream().map(e->new Point(e.getKey().toString(),e.getValue())).toList()));
            charts.add(new Chart("Unique purchasing customers ("+grouping+")","customers",buyers.entrySet().stream().map(e->point(e.getKey().toString(),e.getValue().size())).toList()));
            BigDecimal total=receipts.stream().map(Purchase::total).reduce(BigDecimal.ZERO,BigDecimal::add);
            tables.add(new Table("Sales summary",List.of("Metric","Value"),List.of(
                row("Recorded sales (INR)",total.toPlainString()),row("Receipts",receipts.size()),
                row("Unique buyers",receipts.stream().map(Purchase::customerId).distinct().count()),
                row("Average receipt (INR)",receipts.isEmpty()?"N/A":total.divide(BigDecimal.valueOf(receipts.size()),2,RoundingMode.HALF_UP).toPlainString()))));
            Map<Long,Long> quantities=new HashMap<>();
            Map<Long,BigDecimal> revenue=new HashMap<>();
            Map<Long,String> names=new HashMap<>();
            for (var p:receipts) for(var l:p.lines()){
                quantities.merge(l.productId(),(long)l.quantity(),Long::sum);
                revenue.merge(l.productId(),l.unitPrice().multiply(BigDecimal.valueOf(l.quantity())),BigDecimal::add);
                names.put(l.productId(),l.productName());
            }
            var top=quantities.keySet().stream().sorted(Comparator.<Long>comparingLong(quantities::get).reversed().thenComparingLong(Long::longValue)).toList();
            charts.add(new Chart("Top-selling products (up to 10)","units",top.stream().limit(10).map(id->point(names.get(id),quantities.get(id))).toList()));
            tables.add(new Table("Product sales",List.of("Product","Units","Recorded sales (INR)"),top.stream().map(id->row(names.get(id),quantities.get(id),revenue.get(id).toPlainString())).toList()));
            notes.add("Weekly buckets start Monday; monthly buckets start on day 1. Only receipts inside the selected dates are counted.");
        }
        if (kind == Kind.RETENTION || kind == Kind.MONTHLY) {
            var rate=GrowthAnalysisService.rate(from,to,s.overview().profile().dataAsOf(),history);
            charts.add(new Chart("Repeat-purchase cohort","customers",List.of(point("Prior buyers",rate.eligible()),point("Returned",rate.repeated()))));
            var trends=new ArrayList<Point>();
            LocalDate d=from;
            while(!d.isAfter(to)){
                LocalDate b=bucket(d,group);
                LocalDate next=switch(group){case DAILY->b.plusDays(1);case WEEKLY->b.plusWeeks(1);case MONTHLY->b.plusMonths(1);};
                LocalDate end=next.minusDays(1).isAfter(to)?to:next.minusDays(1);
                var period=GrowthAnalysisService.rate(d,end,s.overview().profile().dataAsOf(),history);
                trends.add(new Point(d.toString(),period.percent()));
                d=next;
            }
            charts.add(new Chart("Repeat-purchase rate by period","%",trends));
            tables.add(new Table("Retention",List.of("Metric","Value"),List.of(row("Repeat-purchase rate",rate.percent()==null?"N/A":rate.percent()+"%"),row("Prior buyers",rate.eligible()),row("Returning buyers",rate.repeated()))));
            // Historical activity uses transactions through the end date and the current customer register.
            LocalDate asOf=to.isAfter(s.overview().profile().dataAsOf())?s.overview().profile().dataAsOf():to;
            int threshold=s.overview().goal()==null?30:s.overview().goal().inactivityDays();
            Map<Long,LocalDate> last=new HashMap<>();
            history.stream().filter(p->!p.purchasedOn().isAfter(asOf)).forEach(p->last.merge(p.customerId(),p.purchasedOn(),(a,b)->a.isAfter(b)?a:b));
            long active=0,inactive=0,unknown=0;
            for(var c:s.customers()) {LocalDate d=last.get(c.customer().id());if(d==null)unknown++;else if(ChronoUnit.DAYS.between(d,asOf)>=threshold)inactive++;else active++;}
            charts.add(new Chart("Customer activity at "+asOf,"customers",List.of(point("Active",active),point("Inactive",inactive),point("No recorded purchase",unknown))));
            notes.add("Retention denominator: distinct customers purchasing in the 30 days before period start. Activity uses current customer register and last recorded purchase; inactivity threshold "+threshold+" days.");
            if(inactive>0) notes.add("Review inactive customer opportunities; confirm consent and available stock before preparing any follow-up.");
        }
        if (kind == Kind.INVENTORY || kind == Kind.MONTHLY) {
            long out=0, low=0, available=0, unknown=0;
            var rows=new ArrayList<List<String>>();
            for(var p:s.products()){
                var d=p.details(); Integer stock=d.unitsInStock();
                String issue=GrowthAnalysisService.catalogueIssue(p,s.overview().profile().dataAsOf());
                String level;
                if(stock==null||stock<0){unknown++;level="Unknown";}
                else if(stock==0){out++;level="Out of stock";}
                else if(stock<=5){low++;level="Low stock";}
                else{available++;level="Available";}
                rows.add(row(d.name(),stock==null?"N/A":stock,level,d.observedOn(),issue==null?"OK":issue));
            }
            charts.add(new Chart("Latest recorded stock","products",List.of(point("Available (>5)",available),point("Low (1-5)",low),point("Out of stock",out),point("Unknown",unknown))));
            tables.add(new Table("Inventory snapshot",List.of("Product","Units","Stock level","Observed on","Data check"),rows));
            notes.add("Inventory is the latest catalogue snapshot, not historical stock at the selected period. Low stock means 1-5 recorded units.");
            if(low+out>0) notes.add("Check low and empty stock physically before ordering or recommending products.");
        }
        if (kind == Kind.GOAL || kind == Kind.MONTHLY) {
            var goal=s.overview().goal(); var m=s.overview().metrics();
            if(goal==null) notes.add("No business goal configured. Set a repeat-purchase goal before starting a worker run.");
            else {
                charts.add(new Chart("Configured goal comparison","%",List.of(new Point("Baseline",m.baseline().percent()),new Point("Current",m.measurement().percent()),new Point("Target",goal.targetPercent()))));
                tables.add(new Table("Configured goal",List.of("Metric","Value"),List.of(row("Goal period",goal.startsOn()+" to "+goal.endsOn()),row("Baseline",m.baseline().percent()==null?"N/A":m.baseline().percent()+"%"),row("Current",m.measurement().percent()==null?"N/A":m.measurement().percent()+"%"),row("Target",goal.targetPercent()+"%"),row("Status",m.status()))));
                notes.add("Goal comparison uses its configured baseline and measurement dates, independently of the report filter.");
            }
        }
        if (kind == Kind.WORKER || kind == Kind.MONTHLY) {
            Instant start=from.atStartOfDay(ZoneOffset.UTC).toInstant(), end=to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant();
            var counts=events.reportEvents(business,start,end);
            Map<String,Long> n=new HashMap<>(); for(Object[] r:counts)n.put((String)r[0],((Number)r[1]).longValue());
            var points=List.of(point("Owner approved",n.getOrDefault("OWNER_APPROVED",0L)),point("Owner rejected",n.getOrDefault("OWNER_REJECTED",0L)),point("Simulated follow-ups completed",n.getOrDefault("SIMULATE_FOLLOWUP",0L)));
            charts.add(new Chart("Worker activity (UTC event dates)","events",points));
            tables.add(new Table("Worker audit summary",List.of("Event","Count"),points.stream().map(p->row(p.label(),p.value())).toList()));
            notes.add("Approval, rejection and simulation events use actual UTC audit timestamps, not synthetic receipt dates. Counts are not actual purchases or customer outcomes.");
        }
        if(receipts.isEmpty()&&(kind==Kind.SALES||kind==Kind.MONTHLY||kind==Kind.RETENTION))notes.add("No receipts recorded inside this period.");
        return new Report(s.overview().profile().name(),from,to,s.overview().profile().dataAsOf(),Instant.now(),kind,charts,tables,notes);
    }
    static boolean between(LocalDate d,LocalDate from,LocalDate to){return !d.isBefore(from)&&!d.isAfter(to);}
    static LocalDate bucket(LocalDate d,Group group){return switch(group){case DAILY->d;case WEEKLY->d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));case MONTHLY->d.withDayOfMonth(1);};}
    private static Point point(String title,long value){return new Point(title,BigDecimal.valueOf(value));}
    private static List<String> row(Object... values){return Arrays.stream(values).map(v->v==null?"N/A":v.toString()).toList();}
}
