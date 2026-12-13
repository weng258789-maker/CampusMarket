const $ = s => document.querySelector(s);
const api = axios.create({baseURL:'/api',timeout:12000});
const dialog=$('dialog'), grid=$('#grid');
const state={scope:'market',category:'',q:'',sort:'new',user:null,demo:false,items:[],role:'全部'};
const cats=['全部','数码','书籍','生活','运动'];
const labels={market:'新鲜上架',mine:'我的发布',stars:'我的收藏',trades:'我的订单'};
const statusText={LISTED:'在售',OFF:'已下架',HELD:'已预订',SOLD:'已售出',PENDING:'待卖家确认',CONFIRMED:'待面交',COMPLETED:'交易完成',CANCELLED:'已取消'};
const esc=v=>String(v??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;').replaceAll("'","&#39;");
const icon=d=>'<svg class="icon" viewBox="0 0 24 24" aria-hidden="true"><path d="'+d+'"/></svg>';
const heart=icon('M12 21 4 13C-3 6 6-2 12 6 18-2 27 6 20 13Z');
const pin=icon('M12 22S4 14 4 9A8 8 0 0 1 20 9Q20 14 12 22ZM15 9A3 3 0 1 0 9 9A3 3 0 0 0 15 9Z');
const price=n=>'<span class="price"><small>¥</small>'+Number(n)+'</span>';
const art=i=>'<img class="cover" alt="'+esc(i.title)+'" src="'+(i.hasPhoto?'/api/items/'+(i.itemId||i.id)+'/photo':'/'+i.art+'.svg')+'">';
const button=(key,title,cls='primary',id='')=>'<button type="button" class="'+cls+'" data-action="'+key+'" data-id="'+id+'">'+title+'</button>';
const options=a=>a.map(v=>'<option>'+v+'</option>').join('');
let timer, serial=0;
function toast(msg){
  clearTimeout(timer);$('#toast').textContent=msg;$('#toast').hidden=false;
  timer=setTimeout(()=>$('#toast').hidden=true,3200);
}
function modal(title,html){
  $('#content').innerHTML='<div class="row"><h2>'+esc(title)+'</h2>'+button('close','×','close')+'</div>'+html+'<p class="error" role="alert"></p>';
  $('.close').setAttribute('aria-label','关闭');
  if(!dialog.open)dialog.showModal();dialog.scrollTop=0;
}
function error(e){
  let msg=e.response?.data?.message||e.message||'操作失败';
  if(e.response?.status===401 && state.user){state.user=null;go('market');}
  if(dialog.open)$('.error').textContent=msg;else toast(msg);
}
function login(register=false) {
  modal(register?'注册校园账号':'登录转角集市',
    '<form id="auth"><label>账号<input required name="username" autocomplete="username" pattern="[a-zA-Z0-9_]{3,24}" placeholder="3–24 位字母、数字或下划线"></label>'+
    (register?'<label>昵称<input name="nickname" maxlength="20" placeholder="在集市展示的名字"></label>':'')+
    '<label>密码<input name="password" type="password" minlength="8" maxlength="48" required placeholder="至少 8 位" autocomplete="'+(register?'new':'current')+'-password"></label>'+
    '<button class="primary wide">'+(register?'注册并登录':'登录')+'</button></form>'+
    button(register?'login':'register',register?'已有账号，去登录':'没有账号？现在注册','wide mini')+
    (!register&&state.demo?'<p class="sub">本地演示 · 可切换两个账号体验面交</p><div class="pair">'+button('buyer','买家 · 阿柚','soft')+button('seller','卖家 · 小林','soft')+'</div>':''));
  $('#auth').dataset.mode=register?'register':'login';
}
async function sign(mode,fields){
  state.user=(await api.post('/'+mode,fields)).data.data;
  dialog.close();toast('你好，'+state.user.nickname);await go('market');
}
function requireLogin(){if(state.user)return true;login();return false;}
async function go(scope) {
  if(scope!=='market'&&!requireLogin())return;
  state.scope=scope;state.category=state.q=$('#query').value='';state.role='全部';
  $('#sort').value=state.sort='new';dialog.close();window.scrollTo(0,0);await refresh();
}
function card(i) {
  return '<article class="card">'+art(i)+'<div class="info"><h3><button class="stretch" data-action="detail" data-id="'+i.id+'">'+esc(i.title)+'</button></h3>'+
    '<div class="row">'+price(i.price)+'<span class="sub">'+esc(i.category)+'</span></div>'+
    '<div class="meta"><span>'+esc(i.seller)+'</span><span>'+pin+esc(i.place)+'</span></div></div>'+
    '<span class="badge">'+(i.state==='LISTED'?esc(i.quality):statusText[i.state])+'</span>'+
    '<button data-action="star" data-id="'+i.id+'" aria-label="'+(i.starred?'取消收藏':'收藏')+'" class="star '+(i.starred?'active':'')+'">'+heart+'</button></article>';
}
function detail(i) {
  let self=i.sellerId===state.user?.id;
  let action=i.state==='LISTED'?(self?button('hide','下架商品','soft wide',i.id):button('buy','预约面交 · ¥'+i.price,'primary wide',i.id)):
    self&&i.state==='OFF'?button('list','重新上架','primary wide',i.id):'<p>'+statusText[i.state]+'</p>';
  modal(i.title,art(i)+'<div class="row">'+price(i.price)+'<span class="pill">'+esc(i.category)+' · '+esc(i.quality)+'</span></div>'+
    '<p>'+esc(i.detail)+'</p><p class="sub">卖家 · '+esc(i.seller)+'<br>面交地点 · '+esc(i.place)+'</p>'+action);
}
function order(t){
  const buying=t.buyerId===state.user.id,open=['PENDING','CONFIRMED'].includes(t.status);
  const step=buying&&t.status==='CONFIRMED'?'complete':!buying&&t.status==='PENDING'?'confirm':'';
  return '<article class="card order"><div class="row"><span class="stamp">订单 #'+t.id+' · '+esc(t.createdAt.slice(0,16).replace('T',' '))+'</span><span class="status">'+statusText[t.status]+'</span></div>'+
    '<div class="row">'+art(t)+'<div class="body"><h3>'+esc(t.title)+'</h3>'+price(t.amount)+'<div class="sub">'+(buying?'卖家 · '+esc(t.seller):'买家 · '+esc(t.buyer))+'<br>面交 · '+esc(t.place)+'</div></div></div>'+
    '<div class="actions">'+(open?button('cancel','取消订单','danger',t.id):'')+(step?button(step,buying?'确认收货':'确认面交','primary',t.id):'')+'</div></article>';
}
async function refresh(){
  const seq=++serial, {scope,category,q,sort}=state, trades=scope==='trades';
  $('#account').textContent=state.user?.nickname||'登录';
  $('#hero').hidden=scope!=='market';$('#sort').hidden=trades;
  document.querySelectorAll('nav button').forEach(b=>b.classList.toggle('on',b.dataset.go===scope));
  $('#heading').textContent=q?'搜索结果':labels[scope];
  $('#filters').innerHTML=(trades?['全部','我买到的','我卖出的']:cats).map(v=>button('filter',v,(trades?state.role:category||'全部')===v?'on':'')).join('');
  grid.classList.toggle('orders',trades);
  const res=await api.get(trades?'/trades':'/items',{params:trades?{}:{scope,category,q,sort}});
  if(seq!==serial)return;
  let rows=res.data.data;
  if(trades&&state.role!=='全部')rows=rows.filter(t=>(t.buyerId===state.user.id)===(state.role==='我买到的'));
  state.items=rows;
  grid.innerHTML=rows.map(trades?order:card).join('')||'<div class="empty">'+(q?'没找到相关商品，换个关键词试试':'这里暂时没有记录')+button('home','回到集市','soft')+'</div>';
}
function publish(){
  modal('发布闲置','<form id="publish">'+
    '<label>商品名称<input name="title" maxlength="48" required placeholder="例如 九成新无线耳机"></label>'+
    '<div class="pair"><label>分类<select name="category">'+options(cats.slice(1))+'</select></label><label>成色<select name="quality">'+options(['全新','几乎全新','轻微使用','明显使用'])+'</select></label></div>'+
    '<div class="pair"><label>价格（元）<input type="number" name="price" required min="0.01" max="999999.99" step="0.01" placeholder="0.00"></label><label>面交地点<input name="place" maxlength="40" required placeholder="校内公共地点"></label></div>'+
    '<label>商品描述<textarea name="detail" maxlength="500" rows="3" required placeholder="使用情况、配件和瑕疵等"></textarea></label>'+
    '<label>实拍照片（选填）<input name="picture" type="file" accept="image/png,image/jpeg,image/webp"></label>'+
    '<button class="primary wide">确认发布</button></form>');
}
async function photo(file){
  if(!file.size)return null;
  if(file.size>10485760)throw Error('请选择 10 MB 以内的图片');
  const img=await createImageBitmap(file), canvas=document.createElement('canvas');
  const k=Math.min(1,850/Math.max(img.width,img.height));
  canvas.width=Math.round(img.width*k);canvas.height=Math.round(img.height*k);
  const ctx=canvas.getContext('2d');ctx.fillStyle='#fff';ctx.fillRect(0,0,canvas.width,canvas.height);ctx.drawImage(img,0,0,canvas.width,canvas.height);img.close();
  const data=canvas.toDataURL('image/jpeg',.76).split(',')[1];
  if(!data||data.length>400000)throw Error('图片过大，请缩小后重试');return data;
}
const prompts={buy:['确认预约','预约后商品将为你保留。请等卖家确认，在约定地点当面验货。本平台不会扣款。'],
 confirm:['确认面交','确认后请按商品标注的地点完成交接。'],complete:['确认收货','请确认已当面收到商品并验货。确认后交易完成，无法撤销。'],cancel:['取消订单','取消后商品将重新上架，其他同学可以预约。']};
async function click(b){
  const {go:dest,action:a,id}=b.dataset;
  if(dest)return go(dest);
  if(a==='close')return dialog.close();
  if(a==='home')return go('market');
  if(a==='filter'){
    if(state.scope==='trades')state.role=b.textContent;else state.category=b.textContent==='全部'?'':b.textContent;
    return refresh();
  }
  if(a==='account')return state.user?modal(state.user.nickname,'<p>账号 · '+esc(state.user.username)+'</p>'+button('logout','退出登录','soft wide')):login();
  if(a==='login'||a==='register')return login(a==='register');
  if(a==='buyer'||a==='seller')return sign('login',{username:a,password:'campus88'});
  if(a==='logout'){await api.post('/logout');state.user=null;return go('market');}
  const i=state.items.find(x=>x.id===Number(id));
  if(a==='detail')return detail(i);
  if(!requireLogin())return;
  if(a==='publish')return publish();
  if(a==='star'||a==='hide'||a==='list'){
    const op=a==='star'&&i.starred?'unstar':a;
    await api.post('/items/'+id+'/'+op);dialog.close();
    toast({star:'已收藏',unstar:'已取消收藏',hide:'已下架',list:'已重新上架'}[op]);return refresh();
  }
  if(prompts[a])return modal(prompts[a][0],'<b>'+esc(i.title)+'</b><p>'+prompts[a][1]+'</p>'+button('do-'+a,prompts[a][0],(a==='cancel'?'danger':'primary')+' wide',id)+button('close','返回','wide mini'));
  if(a.startsWith('do-')){
    const op=a.slice(3);
    await api.post((op==='buy'?'/items/':'/trades/')+id+'/'+op);
    dialog.close();toast({buy:'预约成功，等待卖家确认',confirm:'已确认面交',complete:'交易完成',cancel:'已取消，商品已重新上架'}[op]);
    return op==='buy'?go('trades'):refresh();
  }
}
document.addEventListener('click',async e=>{
  const b=e.target.closest('button[data-action],button[data-go]');if(!b)return;
  b.disabled=true;try{await click(b);}catch(ex){error(ex);}finally{b.disabled=false;}
});
document.addEventListener('submit',async e=>{
  e.preventDefault();const f=e.target,b=f.querySelector('button');if(b.disabled)return;b.disabled=true;
  try{
    const d=Object.fromEntries(new FormData(f));
    if(f.id==='auth')await sign(f.dataset.mode,d);
    if(f.id==='search'){state.q=$('#query').value.trim();await refresh();}
    if(f.id==='publish'){
      d.photo=await photo(d.picture);delete d.picture;
      await api.post('/items',d);toast('发布成功');await go('mine');
    }
  }catch(ex){error(ex);}finally{b.disabled=false;}
});
$('#sort').onchange=e=>{state.sort=e.target.value;refresh().catch(error);};
$('#query').addEventListener('search',()=>{if(!$('#query').value){state.q='';refresh().catch(error);}});
api.get('/session').then(r=>{Object.assign(state,r.data.data);return refresh();}).catch(error);
