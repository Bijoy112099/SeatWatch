const vm=require('node:vm'),assert=require('node:assert/strict');
const code=require('node:fs').readFileSync('assets/watch.js','utf8');
const base={midnight:Date.UTC(2026,11,26,18,30),path:'/cinemas/bengaluru/example/buytickets/ACKB/20261227',title:'Avengers: Doomsday',minutes:910,detail:''};
const tip='\n₹ 600.00\nMAJESTIC\nSold Out\n₹ 500.00\nGRAND\nAvailable\n₹ 350.00\nCLASSIC\nFilling Fast';
async function scan(query={},date='Sun 27 Dec',popup=tip,now=0){
 const body={innerText:'Available\nFast filling'};
 function show(title,format,time){
   return [{tagName:'A',href:'/movies/bengaluru/movie',innerText:title+' (UA13+)'},
   {tagName:'A',href:'?languages=english',innerText:'English',parentElement:{innerText:'English, '+format}},
   {innerText:time+' '+format,getAttribute:k=>k==='aria-label'?'Book '+time:null,dispatchEvent:e=>{
    if(e.type==='mouseover')body.innerText+=popup;
    if(e.type==='mouseout')body.innerText='Available\nFast filling';
   }}];
 }
 const row={querySelectorAll:()=>[...show('King','2D','03:10 PM'),...show(base.title,'Infinity Vision 2D','03:10 PM'),...show(base.title,'3D','03:10 PM'),...show('King','2D','12:00 AM'),...show('Other','IMAX','12:00 PM')]};
 const window={swQuery:{...base,...query}};
 vm.runInNewContext(code,{window,location:{pathname:base.path},document:{body,querySelectorAll:s=>s.includes('pressed')?[{innerText:date}]:[row]},MouseEvent:class{constructor(type){this.type=type}},Date:class extends Date{static now(){return now}},setTimeout:f=>f()});
 await new Promise(r=>setImmediate(r));return window.swResult;
}
(async()=>{
 const list=(await scan({list:true})).results;
 assert.equal(list.length,5);
 assert.equal(list[3].minutes,0);
 assert.equal(list[4].minutes,720);
 assert.equal(list[1].start,Date.UTC(2026,11,27,9,40));
 const result=(await scan({id:list[1].id})).results;
 assert.equal(result.length,1);
 assert.equal(result[0].title,base.title);
 assert.equal(result[0].categories[1].price,'₹ 500.00');
 assert.equal(result[0].categories[0].open,false);
 assert.equal(result[0].categories[1].open,true);
 assert.equal(result[0].categories[2].open,true);
 assert.equal((await scan({title:'King'})).results.length,1);
 assert.equal((await scan({detail:'Infinity Vision 2D'})).results.length,1);
 assert.equal((await scan({detail:'IMAX'})).results.length,0);
 assert.equal((await scan({minutes:911})).results.length,0);
 assert.equal((await scan({title:'Avengers'})).results.length,0);
 assert.ok((await scan({},'Sat 26 Dec')).error);
 assert.ok((await scan({path:'/other'})).error);
 assert.equal((await scan({},undefined,'')).results[0].categories.length,0);
 assert.equal((await scan({},undefined,tip.replace('Available','Unavailable'))).results[0].categories.length,2);
 assert.equal((await scan({},undefined,tip,list[1].start)).results.length,0);
 // A missing category and a confirmed sellout have different alert behavior.
 for (const [status,expected] of [
   ['Few seats left',true], ['FAST FILLING',true],
   ['House Full',false], ['Housefull',false],
   ['Unavailable',undefined], ['Previously available',undefined],
   ['Sales paused',undefined]
 ]) {
   const popup='\nRs. 1,200.00\nBALCONY\n'+status;
   const {results}=await scan({id:list[1].id},undefined,popup);
   const seats=results[0].categories;
   assert.equal(seats.length,expected===undefined?0:1,status);
   if (expected!==undefined) {
     assert.equal(seats[0].name,'BALCONY');
     assert.equal(seats[0].open,expected,status);
   }
 }
 const beforeStart=await scan({id:list[1].id},undefined,tip,list[1].start-1);
 assert.equal(beforeStart.results.length,1);
 assert.equal((await scan({id:list[1].id},undefined,tip,list[1].start)).results.length,0);
 console.log('Show and category checks passed');
})().catch(e=>{console.error(e);process.exitCode=1});
