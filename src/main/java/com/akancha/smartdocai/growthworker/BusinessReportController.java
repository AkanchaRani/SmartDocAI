package com.akancha.smartdocai.growthworker;

import com.akancha.smartdocai.response.ApiResponse;
import com.lowagie.text.*;
import com.lowagie.text.pdf.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import static com.akancha.smartdocai.growthworker.BusinessReports.*;

@RestController
@RequestMapping("/api/growthworker/businesses/{business}/reports")
class BusinessReportController {
    private final BusinessReports reports;
    BusinessReportController(BusinessReports reports){this.reports=reports;}
    @GetMapping
    ResponseEntity<?> preview(@PathVariable long business,@RequestParam LocalDate from,@RequestParam LocalDate to,
            @RequestParam(defaultValue="MONTHLY") Kind kind,@RequestParam(defaultValue="WEEKLY") Group group){
        try{return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(new ApiResponse<>(true,"OK",reports.report(business,from,to,kind,group)));}
        catch(IllegalArgumentException ex){return ResponseEntity.badRequest().body(new ApiResponse<>(false,ex.getMessage(),null));}
    }
    @GetMapping("/{format:pdf|csv}")
    ResponseEntity<?> export(@PathVariable long business,@PathVariable String format,@RequestParam LocalDate from,@RequestParam LocalDate to,
            @RequestParam(defaultValue="MONTHLY") Kind kind,@RequestParam(defaultValue="WEEKLY") Group group){
        try {
            Report r=reports.report(business,from,to,kind,group);
            boolean pdf=format.equals("pdf");
            return ResponseEntity.ok().header(HttpHeaders.CONTENT_DISPOSITION,"attachment; filename=GrowthPilot-"+kind+"-"+from+"."+format)
                .cacheControl(CacheControl.noStore())
                .contentType(pdf?MediaType.APPLICATION_PDF:new MediaType("text","csv",StandardCharsets.UTF_8))
                .body(pdf?pdf(r):csv(r));
        }catch(IllegalArgumentException ex){return ResponseEntity.badRequest().body(new ApiResponse<>(false,ex.getMessage(),null));}
    }
    static byte[] csv(Report r){
        var out=new StringBuilder("\uFEFF");
        line(out,List.of("GrowthPilot AI",r.store(),r.kind().name()));
        line(out,List.of("Period",r.from().toString(),r.to().toString()));
        line(out,List.of("Generated UTC",r.generated().toString()));
        line(out,List.of("Records through",r.recordsThrough().toString()));
        for(var c:r.charts()){
            line(out,List.of(c.title(),c.unit()));
            for(var p:c.points())line(out,List.of(p.label(),p.value()==null?"N/A":p.value().toPlainString()));
        }
        for(var t:r.tables()){line(out,List.of(t.title()));line(out,t.headers());for(var row:t.rows())line(out,row);}
        for(var n:r.notes())line(out,List.of(n));
        return out.toString().getBytes(StandardCharsets.UTF_8);
    }
    private static void line(StringBuilder out,List<String> fields){
        var escaped=new ArrayList<String>();
        for(String f:fields){
            String safe=f==null?"":f;
            // Prevent spreadsheet formulas from user-provided names and labels.
            if(safe.stripLeading().matches("(?s)^[=+@-].*")||safe.startsWith("\t")||safe.startsWith("\r")||safe.startsWith("\n"))safe="'"+safe;
            escaped.add("\""+safe.replace("\"","\"\"")+"\"");
        }
        out.append(String.join(",",escaped)).append("\r\n");
    }
    static byte[] pdf(Report r){
        var bytes=new ByteArrayOutputStream();
        try {
            var doc=new Document(PageSize.A4,36,36,36,36);PdfWriter.getInstance(doc,bytes);doc.open();
            Font title=FontFactory.getFont(FontFactory.HELVETICA_BOLD,18,new Color(15,61,95));
            Font head=FontFactory.getFont(FontFactory.HELVETICA_BOLD,12,new Color(15,61,95));
            Font body=FontFactory.getFont(FontFactory.HELVETICA,9);
            doc.add(new Paragraph("GrowthPilot AI | "+r.kind().name()+" report",title));
            doc.add(new Paragraph(r.store()+" | "+r.from()+" to "+r.to(),head));
            doc.add(new Paragraph("Records through "+r.recordsThrough()+" | Generated "+r.generated()+" (UTC)",body));
            doc.add(new Paragraph("Synthetic data - simulated actions only",head));
            for(var c:r.charts()){
                doc.add(new Paragraph(c.title()+" ("+c.unit()+")",head));
                if(c.points().isEmpty()){doc.add(new Paragraph("No records",body));continue;}
                double max=c.points().stream().filter(p->p.value()!=null).mapToDouble(p->p.value().doubleValue()).max().orElse(0);
                if(c.unit().equals("%"))max=100;
                var grid=new PdfPTable(new float[]{2,3,1});grid.setWidthPercentage(100);grid.setSpacingAfter(8);
                for(var p:c.points()){
                    grid.addCell(cell(p.label(),body));
                    var bar=new PdfPCell();bar.setBorder(0);bar.setPadding(3);
                    float ratio=p.value()==null||max<=0?0:(float)Math.min(1,p.value().doubleValue()/max);
                    if(ratio>0){
                        var track=new PdfPTable(new float[]{Math.max(.001f,ratio),Math.max(.001f,1-ratio)});track.setWidthPercentage(100);
                        var fill=new PdfPCell(new Phrase(" ",body));fill.setBackgroundColor(new Color(39,120,142));fill.setBorder(0);
                        var rest=new PdfPCell(new Phrase(" ",body));rest.setBackgroundColor(new Color(225,235,240));rest.setBorder(0);
                        track.addCell(fill);track.addCell(rest);bar.addElement(track);
                    }
                    grid.addCell(bar);grid.addCell(cell(p.value()==null?"N/A":p.value().toPlainString(),body));
                }doc.add(grid);
            }
            for(var t:r.tables()){
                doc.add(new Paragraph(t.title(),head));
                var grid=new PdfPTable(t.headers().size());grid.setWidthPercentage(100);grid.setHeaderRows(1);grid.setSpacingAfter(8);
                for(String h:t.headers()){var cell=cell(h,head);cell.setBackgroundColor(new Color(225,235,240));grid.addCell(cell);}
                for(var row:t.rows())for(String v:row)grid.addCell(cell(v,body));
                if(t.rows().isEmpty()){var cell=cell("No records",body);cell.setColspan(t.headers().size());grid.addCell(cell);}
                doc.add(grid);
            }
            doc.add(new Paragraph("Interpretation and next steps",head));
            for(String n:r.notes())doc.add(new Paragraph(n,body));
            doc.close();return bytes.toByteArray();
        }catch(DocumentException ex){throw new IllegalStateException("Could not create PDF",ex);}
    }
    private static PdfPCell cell(String text,Font font){var c=new PdfPCell(new Phrase(text,font));c.setPadding(5);c.setBorderColor(new Color(220,230,235));return c;}
}
