/* Shared report renderer: the server computes all metrics and exports. */
const reportKinds = {
    SALES:["Sales Report","बिक्री रिपोर्ट"], RETENTION:["Customer Retention Report","ग्राहक वापसी रिपोर्ट"],
    INVENTORY:["Inventory Report","स्टॉक रिपोर्ट"], GOAL:["Business Goal Progress Report","व्यापार लक्ष्य रिपोर्ट"],
    WORKER:["AI Worker Performance Report","एआई कार्यकर्ता रिपोर्ट"], MONTHLY:["Monthly Business Summary","मासिक व्यापार सारांश"]
};
let reportChoice="MONTHLY", reportGroup="WEEKLY", reportFrom="", reportTo="", reportShop=null, reportSeq=0, reportQuery="";
function shiftDate(value,days){const d=new Date(value+"T00:00:00Z");d.setUTCDate(d.getUTCDate()+days);return d.toISOString().slice(0,10);}
function initializeReport(){
    if(reportShop!==profile().id){reportShop=profile().id;reportTo=profile().dataAsOf;reportFrom=reportTo.slice(0,8)+"01";reportChoice="MONTHLY";reportGroup="WEEKLY";}
}
function reportControls(dashboard){
    initializeReport();
    return '<div class="report-controls"><label>'+t("Report","रिपोर्ट")+'<select id="reportKind" '+(dashboard?'hidden':'')+'>'+Object.entries(reportKinds).map(([key,n])=>'<option value="'+key+'" '+(key===reportChoice?'selected':'')+'>'+t(...n)+'</option>').join("")+'</select></label>'+
        '<label>'+t("From","से")+'<input type="date" id="reportFrom" value="'+esc(reportFrom)+'" required></label>'+
        '<label>'+t("To","तक")+'<input type="date" id="reportTo" value="'+esc(reportTo)+'" required></label>'+
        '<label>'+t("Group trends","समय अवधि")+'<select id="reportGroup">'+[["DAILY","Daily","दैनिक"],["WEEKLY","Weekly","साप्ताहिक"],["MONTHLY","Monthly","मासिक"]].map(([key,en,hi])=>'<option value="'+key+'" '+(key===reportGroup?'selected':'')+'>'+t(en,hi)+'</option>').join("")+'</select></label>'+
        '<button type="button" class="primary" id="reportApply">'+t("Apply","लागू करें")+'</button></div>'+
        '<p class="report-help">'+t("Choose up to 366 days. Sales and retention use receipt dates; worker events use UTC audit dates. Inventory and goal show their own recorded dates.","366 दिनों तक चुनें। बिक्री और ग्राहक वापसी रसीद की तारीख पर आधारित हैं। एआई गतिविधि वास्तविक UTC तारीख पर आधारित है।")+'</p>';
}
function analyticsPanel(dashboard){
    return '<section class="analytics-section"><div class="row"><div><h2>'+t(dashboard?"Business analytics":"Reports & Analytics",dashboard?"व्यापार विश्लेषण":"रिपोर्ट और विश्लेषण")+'</h2><p>'+t("Explore your recorded business data.","अपने व्यापार के दर्ज आँकड़े देखें।")+'</p></div>'+
        (dashboard?action("reports",t("Open reports","रिपोर्ट खोलें")):"")+'</div>'+reportControls(dashboard)+
        (!dashboard?'<div class="report-export tools"><button id="reportPdf" disabled>'+t("Download PDF","पीडीएफ डाउनलोड")+'</button><button id="reportCsv" disabled>'+t("Export CSV","सीएसवी डाउनलोड")+'</button><button id="reportPrint" disabled>'+t("Print report","रिपोर्ट प्रिंट")+'</button></div>':"")+
        '<div id="reportContent" aria-busy="true"><p class="card loading-card">'+t("Loading analytics…","विश्लेषण लोड हो रहा है…")+'</p></div></section>';
}
function reportView(){return heading()+analyticsPanel(false);}
function pointValue(p,unit){return p.value==null?t("N/A","उपलब्ध नहीं"):unit==="INR"?money(p.value):new Intl.NumberFormat(hindi?"hi-IN":"en-IN",{maximumFractionDigits:2}).format(p.value)+(unit==="%"?"%":"");}
function reportChart(c){
    const max=c.unit==="%"?100:Math.max(0,...c.points.map(p=>Number(p.value)||0));
    if(!c.points.length)return '<article class="card report-chart"><h3>'+esc(c.title)+'</h3><p>'+t("No records for this period.","इस अवधि में रिकॉर्ड नहीं हैं।")+'</p></article>';
    return '<article class="card report-chart"><h3>'+esc(c.title)+'</h3><small>'+esc(c.unit)+'</small>'+
        '<div class="report-bars">'+c.points.map(p=>{
            const value=pointValue(p,c.unit), width=p.value==null||!max?0:Math.max(0,Math.min(100,Number(p.value)/max*100));
            return '<div class="report-bar" tabindex="0" title="'+esc(p.label+": "+value)+'" aria-label="'+esc(p.label+": "+value)+'"><span>'+esc(p.label)+'</span><div class="report-track"><i style="width:'+width+'%"></i></div><b>'+esc(value)+'</b></div>';
        }).join("")+'</div></article>';
}
function renderReport(data,dashboard){
    const name=reportKinds[data.kind];
    return '<div class="report-document"><header class="report-banner"><small>GROWTHPILOT AI · '+t("BUSINESS REPORT","व्यापार रिपोर्ट")+'</small><h2>'+esc(data.store)+' — '+t(...name)+'</h2><p>'+date(data.from)+' – '+date(data.to)+' · '+t("Records through","रिकॉर्ड की तारीख")+' '+date(data.recordsThrough)+'</p><p>'+t("Generated","बनाया गया")+" "+new Date(data.generated).toLocaleString(hindi?"hi-IN":"en-IN")+' · '+t("Synthetic data / simulated actions","कृत्रिम डेटा / सिमुलेटेड कार्रवाई")+'</p></header>'+
        '<div class="report-grid">'+data.charts.map(reportChart).join("")+'</div>'+
        (!dashboard?data.tables.map(v=>'<article class="card report-table"><h3>'+esc(v.title)+'</h3>'+table(v.headers.map(esc),v.rows.map(row=>row.map(esc)))+'</article>').join(""):"")+
        '<article class="card report-notes"><h3>'+t("Interpretation & next steps","सारांश और अगले कदम")+'</h3><p>'+t("Record-based guidance, not an AI-generated prediction.","रिकॉर्ड पर आधारित सुझाव, एआई भविष्यवाणी नहीं।")+'</p><ul>'+data.notes.map(n=>'<li>'+esc(n)+'</li>').join("")+'</ul></article></div>';
}
async function loadReport(){
    const panel=el("reportContent");if(!panel||!state)return;
    const dashboard=current==="overview", seq=++reportSeq, business=profile().id;
    reportChoice=dashboard?"MONTHLY":el("reportKind").value;
    reportFrom=el("reportFrom").value;reportTo=el("reportTo").value;reportGroup=el("reportGroup").value;
    const buttons=["reportPdf","reportCsv","reportPrint"].map(el).filter(Boolean);
    buttons.forEach(b=>b.disabled=true);reportQuery="";
    if(!reportFrom||!reportTo||reportFrom>reportTo||(Date.parse(reportTo)-Date.parse(reportFrom))/86400000>365){
        panel.innerHTML='<p class="card error-state">'+t("Choose a valid period of at most 366 days.","अधिकतम 366 दिनों की सही अवधि चुनें।")+'</p>';panel.setAttribute("aria-busy","false");return;
    }
    const query=new URLSearchParams({from:reportFrom,to:reportTo,kind:reportChoice,group:reportGroup}).toString();
    const path=shopUrl()+"/reports";
    panel.setAttribute("aria-busy","true");panel.innerHTML='<p class="card loading-card">'+t("Loading analytics…","विश्लेषण लोड हो रहा है…")+'</p>';
    try{
        const result=await requestData(path+"?"+query);
        if(seq!==reportSeq||!panel.isConnected||profile().id!==business)return;
        panel.innerHTML=renderReport(result,dashboard);reportQuery=query;buttons.forEach(b=>b.disabled=false);
    }catch(e){if(panel.isConnected&&seq===reportSeq)panel.innerHTML='<p class="card error-state">'+esc(e.message)+'</p>';}
    finally{if(panel.isConnected&&seq===reportSeq)panel.setAttribute("aria-busy","false");}
}
async function exportReport(format){
    if(!reportQuery||current!=="reports")return;
    const button=el(format==="pdf"?"reportPdf":"reportCsv");button.disabled=true;
    try{
        const r=await fetch(shopUrl()+"/reports/"+format+"?"+reportQuery,{signal:AbortSignal.timeout(30000)});
        if(!r.ok)throw Error(t("Report export failed. Select Apply and retry.","रिपोर्ट डाउनलोड नहीं हुई। फिर कोशिश करें।"));
        const url=URL.createObjectURL(await r.blob());const a=document.createElement("a");a.href=url;a.download="GrowthPilot-"+reportChoice+"-"+reportFrom+"."+format;document.body.append(a);a.click();a.remove();setTimeout(()=>URL.revokeObjectURL(url),30000);
    }catch(e){notice(e.message,true);}finally{button.disabled=false;}
}
document.addEventListener("click",e=>{
    const id=e.target.id;
    if(id==="reportApply")loadReport();
    if(id==="reportPdf")exportReport("pdf");
    if(id==="reportCsv")exportReport("csv");
    if(id==="reportPrint"&&reportQuery)window.print();
});
document.addEventListener("change",e=>{
    if(e.target.id==="reportKind"&&e.target.value==="WORKER"){
        const now=new Date().toISOString().slice(0,10);el("reportTo").value=now;el("reportFrom").value=shiftDate(now,-29);
    }
    if(["reportFrom","reportTo","reportKind","reportGroup"].includes(e.target.id)){
        reportSeq++;reportQuery="";["reportPdf","reportCsv","reportPrint"].map(el).filter(Boolean).forEach(b=>b.disabled=true);
        const panel=el("reportContent");if(panel){panel.setAttribute("aria-busy","false");panel.innerHTML='<p class="card">'+t("Select Apply to update the report.","रिपोर्ट अपडेट करने के लिए लागू करें चुनें।")+'</p>';}
    }
});
