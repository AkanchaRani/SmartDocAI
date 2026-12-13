let workerRequest = 0;
let workerTimer;
let workerSelection;
let workerBusiness;
let workerWriting = false;
const workerLabels = {
    BASIS_ENQUIRY:["Answer the recorded enquiry","दर्ज पूछताछ का उत्तर"], BASIS_PURCHASE:["Follow up on an earlier purchase","पिछली खरीद पर संपर्क"],
    UNSUPPORTED_EVIDENCE:["Evidence does not support the plan","प्रमाण योजना का समर्थन नहीं करते"], WORKFLOW_ERROR:["Workflow failed","कार्य विफल"], OWNER_UNAVAILABLE:["Owner unavailable","मालिक उपलब्ध नहीं"],
    PENDING:["Queued","कतार में"], ANALYZING:["Checking opportunities","अवसरों की जाँच"], PLANNING:["Planning","योजना बन रही है"],
    AWAITING_APPROVAL:["Needs your approval","आपकी स्वीकृति चाहिए"], EXECUTING:["Approved for simulation","सिमुलेशन स्वीकृत"],
    COMPLETED:["Completed","पूरा हुआ"], FAILED:["Failed","विफल"], REJECTED:["Rejected","अस्वीकृत"],
    AWAIT_NEW_RECEIPTS:["Await later receipts","अगली खरीद की प्रतीक्षा"], RETURN_OBSERVED:["Later purchase observed","बाद की खरीद दर्ज"],
    REVIEW_NEXT_GOAL:["Review the next goal period","अगली लक्ष्य अवधि जाँचें"], EVIDENCE_CHANGED:["Store records changed. Review a new plan.","रिकॉर्ड बदल गए। नई योजना जाँचें।"],
    PROVIDER_UNAVAILABLE:["Model server unavailable","मॉडल सर्वर उपलब्ध नहीं"], RATE_LIMIT:["Model rate limit reached","मॉडल अनुरोध सीमा पूरी"],
    PROVIDER_TIMEOUT:["Model request timed out","मॉडल ने समय पर उत्तर नहीं दिया"], INVALID_MODEL_RESPONSE:["Invalid model decision","मॉडल का निर्णय अमान्य"],
    NO_ELIGIBLE_OPPORTUNITY:["No eligible previous buyer","कोई पात्र पुराना ग्राहक नहीं"], OUTSIDE_GOAL_WINDOW:["Outside the goal period","लक्ष्य अवधि से बाहर"],
    GOAL_REACHED:["Goal reached","लक्ष्य पूरा"], GOAL_MISSING:["Configure a goal first","पहले लक्ष्य तय करें"], POLICY_BLOCK:["Store policy blocks follow-up","दुकान की नीति संपर्क रोकती है"],
    MODEL_CONFIGURATION:["Check the configured model","मॉडल सेटिंग जाँचें"], POLICY_REVIEW_REQUIRED:["Policy exceeds review budget","नीति की समीक्षा आवश्यक"],
    OWNER_REJECTED:["Owner rejected the plan","मालिक ने योजना अस्वीकार की"], PLANNER_STOPPED:["Planner selected no action","योजनाकार ने रुकना चुना"],
    START:["Start run","शुरू"], READ_GOAL:["Read goal","लक्ष्य पढ़ा"], RETRIEVE_CONTEXT:["Read evidence","प्रमाण पढ़े"],
    CHECK_CATALOGUE:["Check price and stock","मूल्य और स्टॉक जाँचे"], CHECK_PERMISSION:["Check consent","सहमति जाँची"], CHECK_POLICIES:["Check policies","नीतियाँ जाँचीं"],
    PRIORITIZE_COHORT:["Rank eligible buyers","पात्र ग्राहकों की प्राथमिकता"], PLAN_ATTEMPT:["Request plan","योजना माँगी"], PREPARE_FOLLOWUP:["Prepare draft","मसौदा तैयार"],
    REQUEST_APPROVAL:["Request owner review","स्वीकृति माँगी"], OWNER_APPROVED:["Owner approved","मालिक ने स्वीकृत किया"],
    SIMULATE_FOLLOWUP:["Simulate follow-up","संपर्क का सिमुलेशन"], RECORD_SIMULATED_INTERACTION:["Save interaction","संपर्क दर्ज"],
    MEASURE_GOAL:["Measure repeat purchases","दोबारा खरीद की गणना"], PAUSE:["Paused","रोका गया"], RESUME:["Resumed","फिर शुरू"],
    EMPTY_COHORT:["No prior buyers in cohort","अवधि में पुराने खरीदार नहीं"], RETRY_LIMIT:["Retry limit reached","पुनः प्रयास सीमा पूरी"],
    PLANNER_CHANGED:["Planner configuration changed","योजनाकार की सेटिंग बदली"], PLANNER_ERROR:["Planner failed","योजनाकार विफल"],
    PROVIDER_INTERRUPTED:["Model request interrupted","मॉडल अनुरोध रुका"], DISCARDED_WHILE_PAUSED:["Paused before plan was saved","योजना सहेजने से पहले रोका गया"]
};
const workerText = code => workerLabels[code] ? t(...workerLabels[code]) : esc(code);
const workerButton = (key,text) => '<button type="button" data-worker="'+key+'">'+text+'</button>';
const ended = stage => ["COMPLETED","REJECTED","FAILED"].includes(stage);

function workerView() {
    return heading() + '<div class="worker-layout"><section class="card" id="workerPanel" aria-live="polite"><p class="loading-card">'+t("Loading worker history…","कार्य इतिहास लोड हो रहा है…")+'</p></section><aside>'+goalCard()+'</aside></div>';
}

async function loadWorker() {
    clearTimeout(workerTimer);
    if(current!=="worker" || !state) return;
    const business=profile().id;
    if(workerBusiness!==business){workerBusiness=business;workerSelection=null;}
    const seq=++workerRequest;
    const panel=el("workerPanel");
    try {
        const path=shopUrl()+"/runs";
        const rows=await requestData(path);
        const selected=rows.find(r=>r.id===workerSelection)||rows.find(r=>!ended(r.stage))||rows[0];
        const d=selected ? await requestData(path+"/"+selected.id) : null;
        if(seq!==workerRequest || current!=="worker" || profile().id!==business || !panel.isConnected) return;
        workerSelection=selected?.id;
        const controls=rows.some(r=>!ended(r.stage)) ? "" : workerButton("start",t("Start worker","कार्यकर्ता शुरू करें"));
        const history=rows.length ? '<label>'+t("Run history","कार्य इतिहास")+'<select id="workerHistory">'+rows.map(r=>
            '<option value="'+r.id+'" '+(r.id===selected.id?"selected":"")+' >#'+r.id+' · '+workerText(r.stage)+'</option>').join("")+'</select></label>' : "";
        panel.innerHTML='<div class="row"><h2>'+t("Worker controls","कार्य नियंत्रण")+'</h2>'+controls+'</div>'+history+
            (d ? workerDetail(d) : '<p class="worker-planner">'+t("The server-configured planner is identified when a run starts. All follow-ups are synthetic.","कार्य शुरू होने पर योजनाकार दिखाया जाएगा। सभी संपर्क सिमुलेटेड हैं।")+'</p><p>'+t("Start a run to review eligible prior buyers.","पात्र पुराने खरीदारों की जाँच के लिए शुरू करें।")+'</p>');
        if(rows.some(r=>!r.paused && !ended(r.stage) && r.stage!=="AWAITING_APPROVAL"))
            workerTimer=setTimeout(loadWorker,2000);
    } catch(err) {
        if(seq===workerRequest && panel.isConnected) panel.innerHTML='<p>'+esc(err.message)+'</p>'+workerButton("refresh",t("Retry","फिर प्रयास करें"));
    }
}

function workerDetail(d) {
    const r=d.run, e=d.evidence, o=d.draft && e?.options[d.selected-1];
    const ref=r.planner==="reference/deterministic";
    let html='<div class="row"><h3>'+workerText(r.stage)+'</h3>'+pill(r.paused?workerText("PAUSE"):ref?t("Deterministic comparison","नियम आधारित तुलना"):esc(r.planner))+'</div>';
    html+='<p class="worker-planner">'+(ref?t("Reference planner: rule-based comparison.","नियम आधारित तुलना।"):t("Configured model: ","कॉन्फ़िगर किया मॉडल: ")+esc(r.planner))+' · '+t("Simulated actions only","केवल सिमुलेटेड कार्य")+'</p>';
    const steps=["ANALYZING","PLANNING","AWAITING_APPROVAL","EXECUTING","COMPLETED"];
    const visited=new Set(d.timeline.map(event=>event.stage));
    html+='<div class="worker-progress">'+steps.map(stage=>'<span class="'+(r.stage===stage?"active":visited.has(stage)?"done":"")+'">'+workerText(stage)+'</span>').join("")+'</div>';
    html+='<p>'+t("Planner attempts","योजना प्रयास")+' '+r.attempts+' / 3</p>';
    if(r.retryAt && !r.paused) html+='<p>'+t("Next recovery check","अगली पुनर्प्राप्ति जाँच")+' · '+esc(new Date(r.retryAt).toLocaleTimeString())+'</p>';
    if(e?.options.length) html+='<h3>'+t("Eligible opportunities","पात्र अवसर")+'</h3><ul>'+e.options.map(x=>
        '<li>'+customerName(x.customer)+' · '+esc(x.product.details.name)+' · '+money(x.product.details.price)+'</li>').join("")+'</ul>';
    if(o) {
        html+='<h3>'+(ref?t("Rule-selected plan","नियम से चुनी योजना"):t("Model-selected plan","मॉडल से चुनी योजना"))+'</h3><p>'+
            customerName(o.customer)+' · '+label(o.channel)+'</p><p>'+esc(d.draft)+'</p><ul>'+
            o.sources.map(x=>'<li>'+t(x.type==="ENQUIRY"?"Enquiry":"Receipt",x.type==="ENQUIRY"?"पूछताछ":"रसीद")+' #'+x.id+' · '+date(x.date)+' · '+esc(x.detail)+'</li>').join("")+'</ul>';
        for(const n of o.recentNotes) html+='<p>'+t("Prior note","पिछला नोट")+' #'+n.id+' · '+esc(n.details.note)+'</p>';
        for(const p of e.policies) html+='<details><summary>'+esc(p.title)+'</summary><p class="policy">'+esc(p.text)+'</p></details>';
    }
    if(e?.memory?.length) html+='<details><summary>'+t("Relevant prior outcomes","पिछले प्रासंगिक परिणाम")+'</summary><ul>'+e.memory.map(m=>'<li>#'+m.runId+' · '+workerText(m.result)+' · '+(m.observedReceiptId?t("Later receipt recorded","बाद की रसीद दर्ज"):t("No later receipt recorded","बाद की रसीद नहीं"))+'</li>').join("")+'</ul></details>';
    if(o) html+=' <p>'+t("Stock checked","स्टॉक जाँचा")+' · '+date(o.product.details.observedOn)+' · '+o.product.details.unitsInStock+' '+t("units","इकाइयाँ")+' · '+label("GRANTED")+'</p>';
    if(!ended(r.stage)){
        html+=workerButton(r.paused?"resume":"pause",r.paused?t("Resume","फिर शुरू करें"):t("Pause","रोकें"));
        if(r.stage==="AWAITING_APPROVAL" && !r.paused) html+='<label><input type="checkbox" id="reviewPolicy"> '+
            t("I checked the draft, consent and all store policies.","मैंने मसौदा, सहमति और सभी नीतियाँ जाँची हैं।")+'</label>'+
            workerButton("approve",t("Approve simulation","सिमुलेशन स्वीकृत करें"))+workerButton("reject",t("Reject","अस्वीकार करें"));
    }
    if(r.result) html+='<p class="worker-result '+(r.stage==="FAILED"||r.stage==="REJECTED"?"failed":"")+'"><strong>'+workerText(r.result)+'</strong></p>';
    if(r.interactionId) html+='<p>'+t("Simulated interaction","सिमुलेटेड संपर्क")+' #'+r.interactionId+
        (d.outcomeReceiptId?' · '+t("Later receipt","बाद की रसीद")+' #'+d.outcomeReceiptId:"")+'</p>'+
        '<p>'+t("Measured through","इस तारीख तक मापा")+' '+date(d.evaluatedThrough)+' · '+d.measured.measurement.repeated+'/'+d.measured.measurement.eligible+
        ' · '+percent(d.measured.measurement.percent)+'</p>'+workerButton("reassess",t("Check later receipts","बाद की रसीदें जाँचें"));
    if(ended(r.stage)) {
        let guidance;
        if(r.result==="AWAIT_NEW_RECEIPTS") guidance=t("Record later purchases, then check receipts to measure what changed.","बाद की खरीद दर्ज करें और परिणाम जांचें।");
        else if(r.result==="RETURN_OBSERVED") guidance=t("A later purchase was recorded. Review the goal and start another run if appropriate.","बाद की खरीद दर्ज हुई। लक्ष्य देखें और जरूरत पर नया कार्य शुरू करें।");
        else if(r.stage==="FAILED") guidance=t("Review the failure and correct the store records or model availability before starting a new run.","विफलता देखें और नया कार्य शुरू करने से पहले रिकॉर्ड या मॉडल ठीक करें।");
        else if(r.stage==="REJECTED") guidance=t("The rejected intervention did not execute. Review other opportunities in a new run.","अस्वीकृत कार्य नहीं चला। नए कार्य में अन्य अवसर देखें।");
        else guidance=t("Review your goal and store records before starting another run.","नया कार्य शुरू करने से पहले लक्ष्य और रिकॉर्ड देखें।");
        html+='<div class="next-step"><h3>'+t("Next step","अगला कदम")+'</h3><p>'+guidance+'</p></div>';
    }
    return html+'<details><summary>'+t("Execution timeline","कार्य समयरेखा")+'</summary><ol>'+d.timeline.map(x=>
        '<li>'+esc(new Date(x.at).toLocaleTimeString())+' · '+workerText(x.tool)+'</li>').join("")+'</ol></details>';
}

document.addEventListener("change",event=>{
    if(event.target.id==="workerHistory"){workerSelection=Number(event.target.value);loadWorker();}
});
document.addEventListener("click",async event=>{
    const button=event.target.closest("[data-worker]");
    if(!button || workerWriting || current!=="worker") return;
    const cmd=button.dataset.worker;
    if(cmd==="refresh"){loadWorker();return;}
    if(cmd==="approve" && !el("reviewPolicy")?.checked){notice(t("Review the policies first.","पहले नीतियाँ जाँचें।"));return;}
    const path=shopUrl()+"/runs", business=profile().id;
    workerWriting=true;button.disabled=true;
    try{
        const key="growth-run-"+business;
        let response;
        if(cmd==="start"){
            const requestKey=sessionStorage.getItem(key)||crypto.randomUUID();
            sessionStorage.setItem(key,requestKey);
            response=await requestData(path,"POST",{requestKey});
            sessionStorage.removeItem(key);
        } else response=await requestData(path+"/"+workerSelection+"/"+cmd,"POST",{policiesReviewed:cmd==="approve"});
        if(current==="worker" && profile().id===business){workerSelection=response.run.id;notice("");await loadWorker();}
    } catch(err){notice(err.message, true);button.disabled=false;}
    finally{workerWriting=false;}
});
