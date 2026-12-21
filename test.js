const vm=require('node:vm'),assert=require('node:assert/strict');
const code=require('node:fs').readFileSync('assets/watch.js','utf8');
async function scan(time='03:10 PM',format='Infinity Vision 2D',category='GRAND',state='Available',date='Sun 27 Dec',title='Avengers: Doomsday'){
 const body={innerText:'AMB Cinemas Kapali: Bengaluru'};
 const row={querySelectorAll:()=>[
   {tagName:'A',href:'/movies/bengaluru/avengers',innerText:title},
   {tagName:'A',href:'?languages=english',innerText:'English',parentElement:{innerText:format}},
   {innerText:format,getAttribute:k=>k==='aria-label'?'Book '+time:null,dispatchEvent:e=>{
    if(e.type==='mouseover')body.innerText+='\n₹ 600.00\nMAJESTIC\nAvailable\n₹ 500.00\n'+category+'\n'+state+'\n₹ 350.00\nCLASSIC\nAvailable';
   }}
 ]};
 const window={};
 vm.runInNewContext(code,{window,location:{pathname:'/ACKB/20261227'},document:{body,querySelectorAll:s=>s.includes('pressed')?[{innerText:date}]:[row]},MouseEvent:class{constructor(type){this.type=type}},Date:{UTC:Date.UTC,now:()=>1798000000000},setTimeout:f=>f()});
 await new Promise(r=>setImmediate(r));return window.swResult;
}
(async()=>{
 assert.equal((await scan()).results[0].value,'₹ 500.00');
 assert.equal((await scan('12:00 PM','MS INFVSN 2D','Grand','Filling Fast')).results[0].value,'₹ 500.00');
 for(const args of [['06:00 PM'],['11:45 AM'],[undefined,'Infinity Vision 3D'],[undefined,'2D'],[,,,,,'King']])assert.equal((await scan(...args)).results.length,0);
 assert.ok((await scan(undefined,undefined,undefined,undefined,'Sat 26 Dec')).error);
 assert.equal((await scan(undefined,undefined,'GRAND','Sold out')).results[0].value,'sold');
 assert.equal((await scan(undefined,undefined,'GRAND','Unavailable')).results[0].value,'');
 assert.equal((await scan(undefined,undefined,'PREMIUM')).results[0].value,'');
 console.log('11 filter checks passed');
})().catch(e=>{console.error(e);process.exitCode=1});
