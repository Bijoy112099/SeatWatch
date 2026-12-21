(function(q){
 const clean=s=>(s||'').replace(/\s+/g,' ').trim(),txt=e=>clean(e.innerText);
 const all=(s,e=document)=>Array.from(e.querySelectorAll(s));
 const lines=()=>document.body.innerText.split(/\n+/).map(clean).filter(Boolean);
 function categories(list){
   let out=[];
   for(let j=1;j<list.length-1;j++){
     if(!/^(?:₹|Rs\.?)\s*[\d,]+(?:\.\d+)?$/i.test(list[j-1]))continue;
     let status=list[j+1],name=list[j];
     let open=/^(available|filling fast|fast filling|few seats left)$/i.test(status);
     if(open||/^(sold out|house ?full)$/i.test(status))out.push({name,open,price:list[j-1]});
   }
   return out;
 }
 const event=(el,type)=>el.dispatchEvent(new MouseEvent(type,{view:window,bubbles:true,relatedTarget:document.body}));
 const wait=ms=>new Promise(resolve=>setTimeout(resolve,ms));
 window.swResult=null;
 async function run(){
   const d=new Date(q.midnight+19800000);
   const expected=d.getUTCDate()+' '+('Jan Feb Mar Apr May Jun Jul Aug Sep Oct Nov Dec'.split(' ')[d.getUTCMonth()]);
   if(location.pathname.toLowerCase()!==q.path.toLowerCase()||
     !all('[aria-pressed="true"]').some(e=>txt(e).toLowerCase().endsWith(expected.toLowerCase())&&Number((txt(e).match(/\d+/)||[])[0])===d.getUTCDate()))
       return {error:'Date unavailable or page could not be verified.'};
   const rows=all('[role="row"]');
   if(!rows.length)return {error:'No readable shows. Try another date or open BookMyShow.'};
   let results=[],seen=new Set();
   for(let row of rows){
     let title='',lang='',fmt='';
     for(let e of all('a,[aria-label^="Book "]',row)){
       if(e.tagName==='A'){
         if(/\/movies\//.test(e.href)){title=txt(e).replace(/\s*\((?:U|A|S|UA[\d+]*)\)$/i,'');lang='';fmt=''}
         else if(/languages=/i.test(e.href)){lang=txt(e);fmt=txt(e.parentElement).slice(lang.length).replace(/^ *, */,'').slice(0,60)}
         continue;
       }
       let m=e.getAttribute('aria-label').match(/^Book (1[0-2]|0?[1-9]):([0-5]\d) (AM|PM)$/i);
       if(!title||!m)continue;
       let minutes=(Number(m[1])%12+(m[3].toUpperCase()==='PM'?12:0))*60+Number(m[2]);
       let start=q.midnight+minutes*60000;
       if(start<=Date.now())continue;
       let screen=txt(e).replace(/^\d+:\d+ [AP]M\s*/i,'');
       let detail=Array.from(new Set([lang,fmt,screen])).filter(Boolean).join(' · ');
       let id=JSON.stringify([title,minutes,detail]);
       if(seen.has(id))continue;
       seen.add(id);
       let r={title,minutes,detail,start,id,categories:[]};
       if(q.list){results.push(r);continue}
       if(q.id? q.id!==id : (title.toLowerCase()!==q.title.toLowerCase()||q.minutes!==minutes||
          (q.detail&&!detail.toLowerCase().includes(q.detail.toLowerCase()))))continue;
       results.push(r);
       if(e.disabled||e.getAttribute('aria-disabled')==='true')continue;
       let before=lines();
       if(categories(before).length)continue;
       event(e,'mouseover');event(e,'mousemove');
       await wait(1100);
       let now=lines(),n=0;
       while(n<before.length&&before[n]===now[n])n++;
       let end=now.length,prev=before.length;
       while(end>n&&prev>n&&now[end-1]===before[prev-1]){end--;prev--}
       r.categories=categories(now.slice(n,end));
       event(e,'mouseout');await wait(500);
     }
   }
   return {results};
 }
 run().then(x=>window.swResult=x).catch(()=>window.swResult={error:'Unable to read this cinema schedule.'});
})(window.swQuery)
