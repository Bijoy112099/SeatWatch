(function(){
 const norm=s=>(s||'').replace(/\s+/g,' ').trim(), txt=e=>norm(e.innerText);
 const all=(s,e=document)=>Array.from(e.querySelectorAll(s));
 const lines=()=>document.body.innerText.split(/\n+/).map(norm).filter(Boolean);
 const price=/^₹\s*[\d,]+(?:\.\d+)?$/;
 function grand(list){
   for(let j=1;j<list.length-1;j++){
     if(!/^grand$/i.test(list[j])||!price.test(list[j-1]))continue;
     let status=list[j+1];
     if(/^(available|filling fast|fast filling|few seats left)$/i.test(status))return list[j-1];
     if(/^(sold out|house ?full)$/i.test(status))return 'sold';
   }
   return '';
 }
 const event=(el,type)=>el.dispatchEvent(new MouseEvent(type,{view:window,bubbles:true,relatedTarget:document.body}));
 const wait=ms=>new Promise(resolve=>setTimeout(resolve,ms));
 window.swResult=null;
 async function run(){
   if(!/\/ACKB\/20261227\/?$/i.test(location.pathname)||! /AMB Cinemas Kapali:\s*Bengaluru/i.test(document.body.innerText)||
     !all('[aria-pressed="true"]').some(e=>/sun\s*27\s*dec/i.test(txt(e))))return {error:'Could not verify the date or cinema.'};
   const rows=all('[role="row"]');
   if(!rows.length)return {error:'No readable show list. Check BookMyShow.'};
   const results=[];
   for(let row of rows){
     let title='',lang='',fmt='';
     for(let e of all('a,[aria-label^="Book "]',row)){
       if(e.tagName==='A'){
         if(/\/movies\//.test(e.href)){title=txt(e);lang='';fmt=''}
         else if(/languages=/i.test(e.href)){lang=txt(e);fmt=txt(e.parentElement).slice(0,75)}
         continue;
       }
       if(!/^Avengers\s*:?\s*Doomsday\b/i.test(title))continue;
       let m=e.getAttribute('aria-label').match(/^Book (12|0?[1-5]):([0-5]\d) PM$/i);
       if(!m|| !/(?:Infinity\s*Vision|MS\s*INFVSN)\s*2D\b/i.test(txt(e)+' '+fmt)||/3D\b/i.test(txt(e)))continue;
       let time=m[1]+':'+m[2]+' PM',start=Date.UTC(2026,11,27,6+Number(m[1])%12,30+Number(m[2]));
       if(start<=Date.now())continue;
       let r={label:time+' · '+(lang||'Language unlisted'),value:'',start}; results.push(r);
       if(e.disabled||e.getAttribute('aria-disabled')==='true')continue;
       let before=lines();
       if(grand(before))continue;
       event(e,'mouseover');event(e,'mousemove');
       await wait(1050);
       let now=lines(),n=0;
       while(n<before.length&&before[n]===now[n])n++;
       r.value=grand(now.slice(n));
       event(e,'mouseout');await wait(550);
     }
   }
   return {results};
 }
 run().then(x=>window.swResult=x).catch(()=>window.swResult={error:'Could not read the booking page.'});
})()
