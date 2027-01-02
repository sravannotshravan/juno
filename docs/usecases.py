"""Makes ~/QwenSetup/Juno-use-cases.pdf: what Juno can be used for, with example pictures.
The pictures are made here, from Juno's real laptop app and the practice websites, filled with made-up examples. Nobody's chats, mail or files are in them. One browser at a time."""
import os,re,sys,subprocess,threading,http.server,socketserver,urllib.parse
R=os.path.expanduser('~/QwenSetup'); src=open(R+'/docs/architecture.py',encoding='utf8').read(); exec(src[:src.index("C('Juno in short')")]); src=open(R+'/docs/architecture.py',encoding='utf8').read()
sys.path.insert(0,R+'/sim'); import sites
SHOTS=os.path.expanduser('~/.cache/juno-work/shots'); os.makedirs(SHOTS,exist_ok=True)

# What the app gets instead of answers from the laptop: made-up models, chats, readings and memories.
STUB='''<script>{const M=[{id:'q',name:'Qwen4-35B-A3B',photos:true,room:131072},{id:'e',name:'Gemma 4 E2B',photos:true,room:65536},{id:'n',name:'Nemotron 3.5 Bolt E4B',photos:false,room:65536}],now=Math.floor(Date.now()/1000);
const A={status:{models:M,home:'/home/you',pictures:true,limits:{limit:null,buffer:.3},laptop:'laptop'},history:{items:[['Gift for Maya',0],['Weekend in Ooty',0],['Sales report',1],['Shop website',1],['Morning news',2]].map(([title,d],i)=>({id:'c'+i,title,ts:now-d*86400-i*900,folder:'',path:'',busy:false}))},
models:{loaded:'q',loading:null,now:'idle',waiting:0,goes:720,stays:false,boot:'',models:M.map((m,i)=>({id:m.id,name:m.name,photos:m.photos,added:false,gone:true,size:[38e9,4.4e9,6.9e9][i],eyes:false}))},hub:{items:[]},keys:{keys:[],presets:[]},info:{phones:[{id:'p',name:'Your phone',added:'2026-12-20T10:00'}],screen:true},bench:{run:{on:false},models:M.slice(0,2),board:[]},
learned:{plans:[{text:'Pay the electricity bill',date:'Reminder, tomorrow 18:00',id:'1'},{text:'Search the tech news and sum it up in five lines',date:'Task, on weekdays 8:00',id:'2'}],memories:['You are vegetarian.','Your sister Maya likes cows and painting.','You prefer short answers.'].map((t,i)=>({text:t,date:'',id:'m'+i})),lessons:[{text:'The music app opens its search with Ctrl+K.',date:'2026-12-22',id:'l'}],kinds:[],chat:''}};
window.fetch=async(u,o)=>{const b=JSON.parse(o?.body||'{}'),op=b.op;if(['watch','follow'].includes(op))return new Promise(()=>{});const l=op==='shell'&&window.SHELL?[{t:'shell',...window.SHELL}]:op==='stats'&&window.STATS?window.STATS:[];if(l.length)return new Response(new ReadableStream({start(c){for(const x of l)c.enqueue(new TextEncoder().encode(JSON.stringify(x)+'\\n'))}}));return new Response(JSON.stringify({t:'ok',...(A[op]||{})})+'\\n')}}</script>'''
# Fills the open chat of the app: what was said, the steps, the cards and an open question.
SET='''const chat_=(title,items,ask,extra={})=>{tab=extra.code?'code':'chat';const p=now();p.id='a'.repeat(16);p.model='q';p.loading=false;p.st={title,busy:!!(ask||extra.busy),model:'q',asks:ask?[{id:'x',all:false,detail:'',...ask}]:[],forms:[],tools:ALL,deep:true,ctx:{used:21000,room:131072,at:91750,own:9000,photos:4000,chat:8000,max:131072,limit:null,buffer:.3},...(extra.st||{})};p.items=items;paint(true);talk();T.scroll.scrollTop=1e9};
const U=t=>({k:'user',text:t,i:0}),X=t=>({k:'text',text:t}),S=(title,detail='Done',scene='')=>({k:'tool',title,detail,state:'ok',scene}),K=(kind,title,items,o={})=>({k:'card',card:{kind,title,items,total:'',note:'',...o}});'''
# The example pictures: name, width, height, and what is on them. A page starts with "site:", a drawing with "html:".
SC={
'gift':(700,850,'''chat_('Gift for Maya',[U('My sister turns 20. She likes cows and painting. Find a gift under ₹1,000 with fast delivery.'),S('Searched online: cow plushie gift'),S('Read plushworld.example'),S('Compared 11 results'),K('options','Three gifts that fit',[{title:'Running cow plushie, 35 cm',detail:'4.4 stars from 1,280 ratings, arrives Friday',value:'₹650',link:'https://plushworld.example/cow'},{title:'Paint set, 24 colours',detail:'4.6 stars from 3,410 ratings, arrives Saturday',value:'₹799',link:'https://artshop.example/set'},{title:'Cow mug with a lid',detail:'4.1 stars from 212 ratings, arrives Friday',value:'₹449',link:'https://mugs.example/cow'}]),X('**The plushie fits best:** well rated by many people, and it arrives in time.')])'''),
'costs':(700,670,'''chat_('Weekend in Ooty',[U('What will the weekend in Ooty cost the three of us?'),S('Worked it out'),K('costs','Two days for three',[{title:'Bus, both ways',value:'₹3,840'},{title:'Hotel with breakfast',value:'₹4,368'},{title:'Food',value:'₹3,000'},{title:'Toy train',value:'₹1,800'}],{total:'₹13,008',note:'Bus and hotel are from the pages I read. Food is an estimate.'})])'''),
'plan':(700,760,'''chat_('Weekend in Ooty',[U('Plan Saturday for us. We arrive at 9.'),S('Searched online: Ooty sights opening hours'),S('Looked up the weather in Ooty'),K('plan','Saturday in Ooty',[{title:'Botanical garden',value:'9:30',detail:'Best before the crowds. Two hours.'},{title:'Lunch near Charing Cross',value:'12:30',detail:'Three vegetarian places within ten minutes.'},{title:'Toy train to Coonoor',value:'14:00',detail:'Seats sell out, so book before.'},{title:'Tea factory',value:'16:30',detail:'Closes at 18:00.'}],{note:'Light rain after 17:00. Take a jacket.'})])'''),
'remind':(700,590,'''chat_('Reminders',[U('Remind me tomorrow at 6 in the evening to pay the electricity bill. And every weekday at 8, tell me the tech news.'),S('Planned a reminder'),S('Planned a task'),X('Both are set:\\n\\n- **Tomorrow, 18:00:** pay the electricity bill\\n- **On weekdays, 8:00:** the tech news in five lines\\n\\nYou find them under **Learned**, **Planned**.')])'''),
'private':(760,820,'''chat_('Private chat',[]);now().shut=['private','online'];now().leave='delete';paint(true);document.querySelector('.lockb').click()'''),
'scenes':(1240,320,'''document.body.innerHTML='';document.body.style.cssText='background:#0f1f22';const g_=h('div',{style:'display:grid;grid-template-columns:repeat(9,1fr);padding:14px 4px;--ink:#f6efdf;--gold:#ffb01f'});document.body.append(g_);for(const off of [0,1])for(const [k,on,no] of [['private','Private chat: off','Private chat: on'],['gone','Kept','Deleted'],['nomem','Memories','Memories: off'],['nolesson','Lessons','Lessons: off'],['offline','Online','Offline'],['nofiles','Files','Files: off'],['noscreen','Desktop','Desktop: off'],['nomail','Mail','Mail: off'],['all','Everything','Everything: off']]){const e=little(k,'');e.style.cssText='display:flex;flex-direction:column;align-items:center;gap:14px;padding:16px 0;min-height:0';const b=e.querySelector('b');b.textContent=off?no:on;b.style.cssText='font-size:14px;font-weight:400;color:#d5dcd8';e.far=e.goal=off;g_.append(e)}'''),
'learned':(700,620,'''view='learned';paint(true)'''),
'mail':(700,890,'''chat_('Mail',[U('What needs my attention in my mail? Answer Sam that Friday works.'),S('Searched your mail'),S('Read an email'),X('**Two things need you:**\\n\\n1. **Sam** asks whether Friday at 17:00 works.\\n2. **The library** wants two books back by Monday.\\n\\nHere is the reply to Sam:'),{k:'draft',id:'d',account:'you@example.com',to:'sam@example.com',sender:'sam@example.com',subject:'Friday?',text:'Hi Sam,\\n\\nFriday at 17:00 works for me. See you there!',sent:false}])'''),
'texts':(700,760,'''chat_('Messages',[U('Send this on Teams to everybody on my list, with their own name.'),S('Wrote its notes','- [ ] Asha Rao'),S('Clicked the search box'),S('Opened the chat with Asha Rao')],{title:'Send this message',what:'To Asha Rao:\\n\\nGood afternoon, Dr. Asha,\\n\\nwe have a project ready and would be grateful for your guidance.\\n\\nThank you.\\nMina and Leo',detail:'After this OK, the same message also goes to the others you named, without another question. Juno checks each name first.',words:{yes:'Send',no:"Don't send"}})'''),
'hotel':(760,600,'site:stayfinder.test/?sort=price|Clicking the cheapest one with breakfast|640|478'),
'pay':(700,890,'''chat_('Weekend in Ooty',[U('Book the cheapest hotel in Ooty that includes breakfast.'),S('Opened stayfinder.test'),S('Sorted by the lowest price'),S('Clicked Reserve')],{title:'Allow this',what:'Click “Confirm and pay”, in Google Chrome',detail:'This looks like something that costs money. Because of that, you will be asked once more.',bill:{item:'Tea Garden Stay, 1 night',seller:'StayFinder',rows:[['Room for 3 guests','₹3,900'],['Tax','₹468']],total:'₹4,368',pay:'the card saved in your account',refund:'Free cancellation until 5 days before'}})'''),
'music':(760,520,'site:tunebox.test/|Adding “Blue Hills”|500|424'),
'form':(760,430,'site:walkingclub.test/|Typing the name|228|232'),
'trick':(760,440,'site:hillnews.test/|Opening the story|645|366'),
'doc':(700,600,'''chat_('Sales report',[U('Make a Word document about the three gifts, with pictures, prices and links.'),S('Took 3 screenshots'),S('Read them again and compared the prices'),S('Made Gifts for Maya.docx'),{k:'tool',title:'Sent you a file',state:'ok',detail:'',files:[{name:'Gifts for Maya.docx',size:412000,path:'/home/you/Documents/Gifts for Maya.docx'}]},X('It has a page for each gift, with its picture, the price and a link. **Not checked:** whether the mug is still in stock.')])'''),
'chart':(700,740,'''chat_('Sales report',[U('Show me the sales of the last six months.'),S('Read sales.xlsx'),K('chart','Sales, July to December',[['July',42],['August',47],['September',39],['October',58],['November',71],['December',96]].map(([t,n])=>({title:t,value:'₹'+n+',000',n})),{note:'December was the best month, 35% above November.'})])'''),
'sum':(700,660,'''chat_('Long report',[U('Sum up this 60-page report in ten lines, and tell me what I have to decide.'),S('Read report.pdf, pages 1 to 60'),K('facts','What it says',[{title:'About',value:'Moving the shop online'},{title:'Cost',value:'₹4.2 lakh in the first year'},{title:'Pays off',value:'After about 14 months'}]),X('**You have to decide** two things: which payment service to use, and whether to keep the old stock list.')])'''),
'job':(700,730,'''chat_('Job hunt',[U('Compare my resume with this job page and tell me what is missing.'),S('Read resume.pdf'),S('Read jobs.example/python-developer'),K('checklist','What the job asks for',[{title:'Python and Git',detail:'In your projects',done:true},{title:'A project with an API',detail:'In your second project',done:true},{title:'Docker',detail:'You used it, but it is not on the page',done:false},{title:'Tests',detail:'Not mentioned anywhere',done:false}]),X('Add the two missing points **only if you can talk about them.**')])'''),
'find':(700,470,'''chat_('Gift again',[U('What was the stuffed animal we found for my sister?'),S('Found an earlier chat'),S('Read an earlier chat'),X('The **running cow plushie, 35 cm**, for ₹650. We found it in the chat “Gift for Maya”, and you wanted to order it by Thursday.')])'''),
'code':(700,850,'''chat_('Shop website',[U('The cart shows the wrong total when I remove something. Find out why and fix it.'),S('Read cart.js'),S('Search in files: total'),X('The total is only worked out when something is **added**. I’ll do it after each change.')],{title:'Edit cart.js',what:'cart.js',detail:'@@ -12,6 +12,7 @@\\n function remove(id) {\\n   items = items.filter(x => x.id !== id)\\n+  updateTotal()\\n   draw()\\n }'},{code:true,st:{folder:'/home/you/shop',agent:'build'}})'''),
'shell':(760,780,'''window.SHELL={set:{0:[['you@laptop',2,null,1],[':~/shop$ npm test',null,null,0]],1:[['  12 tests passed',2,null,0]],2:[['you@laptop',2,null,1],[':~/shop$ python3 server.py',null,null,0]],3:[['Serving on http://127.0.0.1:3000',null,null,0]],4:[['',null,null,0]]},first:0,count:5,cursor:[4,0],size:[14,80],title:'',runs:'python3',folder:'/home/you/shop',secret:false,alive:true,by:'juno'};shellsOpen.add('a'.repeat(16));chat_('Shop website',[U('Run the tests, then start the shop so that I can try it.'),S('$ npm test'),S('$ python3 server.py'),X('All 12 tests pass, and the shop runs on port 3000. Stop it with **Ctrl+C** in the shell.')],null,{st:{shell:{runs:'python3',secret:false}}})'''),
'image':(700,600,'''chat_('Pictures',[U('Paint a red bicycle leaning on a blue wall, in the morning light.')],{title:'Switch to image mode',what:'It makes: a red bicycle leaning on a blue wall, morning light',detail:'Every loaded model is unloaded first, to make room for the image model.',words:{yes:'Switch',no:'Stay in chat',mode:'square'}})'''),
'paint':(700,440,'''chat_('Pictures',[U('Make the wall green.'),{k:'tool',title:'Changing your picture…',state:'run',scene:'repaint',detail:'',live:'',part:.62}],null,{busy:true});const e_=little('repaint','62%');e_.far=.62;T.tail.replaceChildren(e_)'''),
'limits':(700,700,'''view='settings';paint(true)'''),
'phone':(420,560,'html:phone'),
}
# The frame of a browser around a practice website, with Juno's name at the pointer.
def framed(arg):
    url,say,x,y=arg.split('|'); host,_,rest=url.partition('/'); path,_,q=rest.partition('?'); body=sites.SITES[host]('/'+path,dict(urllib.parse.parse_qsl(q)),{})
    return f'''<!doctype html><meta charset=utf-8><style>body{{margin:0;background:#dfe5e3;font:14px "Ubuntu Sans",sans-serif}}.w{{margin:12px;border-radius:10px;overflow:hidden;box-shadow:0 6px 22px #0004;height:calc(100vh - 24px);display:flex;flex-direction:column;background:#fff}}.b{{background:#eceff1;padding:9px 12px;display:flex;gap:8px;align-items:center}}.b i{{width:11px;height:11px;border-radius:50%;background:#c4ccd0}}.b span{{flex:1;background:#fff;border-radius:14px;padding:4px 14px;color:#445}}iframe{{border:0;flex:1}}.p{{position:absolute;left:{x}px;top:{y}px}}.p svg{{filter:drop-shadow(0 0 9px #2f8fff)}}.p b{{position:absolute;{'right:2px' if int(x)>520 else 'left:20px'};top:20px;white-space:nowrap;background:#1769d1;color:#fff;border-radius:12px;padding:4px 11px;font-weight:600;box-shadow:0 0 14px #2f8fff99}}</style>
<div class=w><div class=b><i></i><i></i><i></i><span>https://{html.escape(url.split("?")[0])}</span></div><iframe srcdoc="{html.escape(body)}"></iframe></div><div class=p><svg width=22 height=26 viewBox="0 0 22 26"><path d="M2 1v20l5.500-5 3.700 8.500 3.600-1.600-3.700-8.200H19z" fill="#111" stroke="#fff" stroke-width=1.600 /></svg><b>Juno · {html.escape(say)}</b></div>'''
# A drawing of the notifications on the phone.
PHONE='''<!doctype html><meta charset=utf-8><style>body{margin:0;background:linear-gradient(160deg,#16383c,#0b1c20);color:#f3efe3;font:15px "Ubuntu Sans",sans-serif;height:100vh}h1{font-weight:300;font-size:58px;margin:34px 26px 0}p.d{margin:0 28px 24px;color:#bcd}.n{margin:0 16px 12px;background:#22444a;border-radius:18px;padding:14px 16px}.n small{color:#a9c2c0;display:flex;gap:7px;align-items:center}.n b{display:block;margin:6px 0 3px}.m{height:6px;border-radius:3px;background:#0005;margin:11px 0 3px}.m i{display:block;height:6px;border-radius:3px;width:64%;background:#f0b445}.a{display:flex;gap:22px;margin-top:11px;color:#f0b445;font-weight:600}svg{width:13px}</style><h1>8:42</h1><p class=d>Tuesday, 29 December</p>
<div class=n><small>STAR Juno, now</small><b>Making a picture</b>64%, about 8 seconds left<div class=m><i></i></div><div class=a><span>Stop</span></div></div><div class=n><small>STAR Juno, now</small><b>Change a file?</b>~/Documents/Shopping.txt<div class=a><span>Allow</span><span>Don’t allow</span></div></div><div class=n><small>STAR Juno, 5 min</small><b>Reminder</b>Pay the electricity bill</div>'''.replace('STAR','<svg viewBox="0 0 48 48"><path fill="#f0b445" d="M24 3c2.6 13.6 7.4 18.4 21 21-13.6 2.6-18.4 7.4-21 21-2.6-13.6-7.4-18.4-21-21 13.6-2.6 18.4-7.4 21-21z"/></svg>')
class Page(http.server.BaseHTTPRequestHandler):
    """Serves the app with made-up answers, a practice website in a frame, or a drawing."""
    # Nothing is written down.
    def log_message(self,*a): pass
    # Gives one page or file.
    def do_GET(self):
        u=urllib.parse.urlsplit(self.path); n=u.path.strip('/'); k=urllib.parse.parse_qs(u.query).get('s',[''])[0]; ty='text/html; charset=utf-8'
        if n in ('app.js','app.css','star.svg'): b=open(R+'/files/juno/'+n,'rb').read(); ty={'js':'text/javascript','css':'text/css','svg':'image/svg+xml'}[n.split('.')[-1]]
        elif k in SC:
            a=SC[k][2]; b=(framed(a[5:]) if a.startswith('site:') else PHONE if a.startswith('html:') else open(R+'/files/juno/index.html',encoding='utf8').read().replace('<script src',STUB+'<script src').replace('</body>',f'<script>{SET}\nfly=()=>{{}};document.head.append(Object.assign(document.createElement("style"),{{textContent:"aside{{display:none!important}}body{{display:block!important}}.shb{{visibility:hidden}}"+(/shell|private/.test(location.search)?".shb{{visibility:visible}}":"")}}));setTimeout(()=>{{try{{{a}}}catch(e){{document.title="BAD "+e;document.body.textContent="BAD "+e.stack}}}},500)</script></body>')).encode()
        else: self.send_error(404); return
        self.send_response(200); self.send_header('Content-Type',ty); self.end_headers(); self.wfile.write(b)
# Takes all pictures, one after the other.
def shoot(only=()):
    s=http.server.ThreadingHTTPServer(('127.0.0.1',0),Page); threading.Thread(target=s.serve_forever,daemon=True).start()
    for k,(w,h_,_) in SC.items():
        if only and k not in only: continue
        subprocess.run(['google-chrome','--headless=new','--disable-gpu','--no-first-run','--hide-scrollbars','--force-device-scale-factor=1.7',f'--window-size={w},{h_}','--virtual-time-budget=7000','--user-data-dir='+SHOTS+'/prof',f'--screenshot={SHOTS}/{k}.png',f'http://127.0.0.1:{s.server_port}/?s={k}'],capture_output=True,timeout=40)
    s.shutdown()
if 'shots' in sys.argv: shoot([a for a in sys.argv[1:] if a!='shots']); raise SystemExit

COUNT=[0]
# One use case: what to say, what happens, what it asks, and a picture.
def U(name,say,does,asks='Nothing.',pic='',tip=''):
    COUNT[0]+=1; img=''
    if pic:
        from PIL import Image; import io; i=Image.open(f'{SHOTS}/{pic}.png').convert('RGB'); o=io.BytesIO(); i.save(o,'JPEG',quality=86); img=f'<img alt="{html.escape(name)}, an example" src="data:image/jpeg;base64,{base64.b64encode(o.getvalue()).decode()}">'
    E.append(f'<div class="uc{" pic" if pic else ""}"><div><h3>{m(name)}</h3><p class="say">{m(say) if say.startswith("(") else "“"+m(say)+"”"}</p><p>{m(does)}</p><p class="ask"><b>It asks:</b> {m(asks)}</p>'+(f'<p class="tip">{m(tip)}</p>' if tip else '')+f'</div>{img}</div>')

C('How to read this')
P('This is a collection of what Juno can do for you, taken from what we built and tried together. For each use there is **something to say**, what then happens, and what Juno asks you first. Say it in your own words: these are only examples.')
P('**The pictures are examples.** They show Juno’s real laptop app and the practice websites, filled with made-up people, prices and files. None of your chats, mail or names are in here. The phone shows the same in a similar layout.')
H('Which part to use')
T(['You want to','Use'],[['Ask, search, plan, write, handle mail or files','**Chat**, on the phone or the laptop'],['Have something done on the laptop’s screen','**Chat**, with the screen allowed'],['Change or write programs','**Code**, in the folder of your project'],['Work in a terminal together','The **Shell** of a chat or task'],['Control the laptop with your voice, sitting at it','**OpenSky**, with Super + Alt + O'],['Make many picture variants by hand','**ComfyUI**']],[52,48])
H('What it asks you')
L('**Nothing**, when it only looks: searching, reading, sums.','**Once**, before it changes a file, runs a command, uses the screen, or sends the first of the messages you asked for.','**Twice**, for money, deleting, mail and private details. No setting turns that off.')

C('Finding and deciding')
U('Find a gift, or anything to buy','Find a gift under ₹1,000 for my sister. She likes cows and painting. It has to arrive by Friday.','Searches online with its own search engine, opens the pages, compares prices, ratings and delivery, and shows the best on a card. Tap one to go on with it.','Nothing, until it should be ordered.','gift','Say what matters most: price, speed or quality. Check the price yourself before you pay.')
U('Look something up, with sources','What changed in the new Ubuntu version? Give me the links.','Searches, reads the pages, and answers in its own words with the links.','Nothing. Only the search words leave the laptop.')
U('Work out what something costs','What will the weekend in Ooty cost the three of us?','Takes the prices it has read, adds them up with a real calculator, and says what is only an estimate.','Nothing.','costs')
U('Plan a day or a trip','Plan Saturday in Ooty for us. We arrive at 9.','Looks up opening hours and the weather, and puts the day in order.','Nothing.','plan')
U('Find something from an earlier chat','What was the stuffed animal we found for my sister?','Searches your earlier chats by words and by meaning, so it finds the plushie although you call it something else.','Before it reads a chat with mail or private files.','find')

C('Your day')
U('Reminders and regular tasks','Remind me tomorrow at 6 to pay the bill. Every weekday at 8, tell me the tech news.','Sets them on the laptop. A task is done by itself at that time, and you get the result as a chat.','Nothing for a reminder. A task asks when it needs an OK.','remind','The laptop has to be on at that time.')
U('Let it remember things about you','Remember that I’m vegetarian.','Keeps it for all later chats. Under **Learned** you see everything it knows, and can delete it.','Nothing.','learned')
U('Talk instead of type','Tap the microphone, and speak.','Your words are written behind what is already there. The sound is turned into text on the phone or laptop itself.','Permission for the microphone, once.')
U('Small things in between','What is 18% of 4,368? Turn the volume down. Ring my phone.','Sums, weather, sound, brightness, the clipboard, and finding your phone.','Before it rings the phone or locks the laptop.')
U('Keep an eye on it from the phone','(Nothing to say: the notification is there while Juno works.)','Shows the current step and how far it is, and brings each question with its buttons, also when the app is closed. **Stop** works without unlocking.','You answer right in the notification.','phone')

U('Watch Juno work from your phone','(“Claim the free game of the day for me.” The app changes to **Live view** by itself.)','Shows the laptop’s screen live, with the tasks of the job ticking off. Tap **Thinking** to read what Juno thinks, write in the box to steer it, or tap **Stop**.','**Laptop screen** is on in the chat, and a model that can see pictures.')
U('Start from the home screen','(**Settings**, **Make it yours**, **Widgets**, then tap the box, the microphone or a button.)','Opens a new chat with the keyboard or the microphone, or goes straight to a photo, your files, Code, Mail or the laptop.','Nothing.')
U('Load a model before you need it','(In the widget “My laptop”: pick a model with the arrows, then **Load**.)','Loads it on the laptop and shows when it is ready, next to how busy the processor, the memory and the graphics card are. **Unload** frees the graphics card again.','Nothing. While a model works, the button is off.')
U('Tidy your inbox','(**Mail**, **Select**, pick some emails, then the bin.)','Moves them to the trash of their own account.','Twice. The model can’t do it, only you.')

C('Skills, more tools, and making it yours')
P('**Skills and MCP** is in the sidebar on the laptop and in the menu on the phone. Colours, text size and your own commands are under **Settings**, **Make it yours**.')
U('Teach Juno a job','(**Skills and MCP**, **Find skills**, then **pdf**.) Merge these three PDFs and add page numbers.','Scans the skill before you install it and shows you what it found. After that, Juno reads it whenever a job fits.','Before it installs the skill, and before a program in it runs.','','A clean scan doesn’t prove that a skill is harmless.')
U('Connect another tool','(**Find servers**, search for weather, and add one without a key.) What will the weather be in Ooty on Sunday?','Uses the server’s tool and says where the answer is from.','For tools that do more than read. Twice for money and deleting.','','What you ask a server on the internet goes to whoever runs it.')
U('Change the chat by saying it','Don’t look anything up in this chat.','Takes this chat offline. “You can go online again” brings it back, with your fingerprint or passphrase.','Only on the way back.')
U('Use one server by its name','/weather will it rain in Ooty on Sunday?','Every server that is on has a command with its name. If it has ready-made prompts, they are in the same list, and their text goes into the message box for you to read first.','As always with that server.')
U('Use a command','/compact','Sums up the earlier part of the chat, to make room. Type only `/` to see all commands.','Nothing.')
U('Make your own command','(**Make it yours**, **Add a command**: morning, “Tell me the weather, my reminders for today and three tech headlines.”) /morning','Does all of it, each time you type `/morning`.','Nothing.')
C('Private chats, and what Juno may reach')
P('The lock opens the switches: **Privacy** at the top on the laptop, or the small lock at the bottom right of a new chat on the phone. They count only for that chat.')
U('Ask something that nobody should find later','(Switch on **Private chat** and **Delete when I leave**.) I need advice about something personal.','Saves no memories and no lessons. When you open another chat, close Juno, or are away for half an hour, the chat is gone for good.','On the phone, before a swipe back deletes it.','private')
U('Keep a private chat, but locked','(Switch on **Private chat** only.) Help me plan a surprise party.','Encrypts the chat on the laptop. It opens with your passphrase, or with your fingerprint on the phone.','For a new passphrase, the first time.','','A forgotten passphrase can’t be recovered.')
U('Work without the internet','(Switch off **Go online**.) Sum up this contract.','Nothing is looked up, and its commands have no network either. If something needs the internet, Juno says so.','Nothing.')
U('Only talk, touch nothing','(Switch off **Everything**.) Help me think this decision through.','No files, no screen, no mail, nothing online. Juno still answers, works out sums and sets reminders.','Nothing.')

C('Mail and messages')
U('Go through your mail','What needs my attention in my mail?','Reads the newest mail and says what needs you, by when.','Nothing for reading.')
U('Answer a mail','Answer Sam that Friday works.','Writes the reply and shows it on a card. You can change every word. It goes out only when you tap **Send** and confirm.','Twice, always.','mail')
U('Send a message to a whole list','Send this on Teams to everybody on this list, with their own name.','Asks once, for the first message. The others then get the same text with their own name. Before each one, code checks that the open chat is really with a person on your list. Whoever can’t be found is named at the end.','Once, for the first.','texts','Read the first message carefully: its text goes to everybody. Watch the first two or three.')

C('Using the laptop’s screen')
P('Juno sees the screen and uses the mouse and keyboard, like a person. Its name is at the pointer. **Touch the mouse or a key, and it stops at once.**')
U('Search and compare on websites','Find the cheapest hotel in Ooty with breakfast, and tell me the refund policy.','Opens the page, sorts, scrolls and reads. It writes down what it needs before it goes on.','Once, for using the screen.','hotel')
U('Book or order something','Book it.','Goes through the pages up to the last button. Before it pays, you see what it is, the total, and how it is paid.','**Twice**, with the bill.','pay','You sign in and scan payment codes yourself. Juno waits for that.')
U('Play music','Play Blue Hills in my music app.','Opens the app, searches with its shortcut, and starts the song.','Once, for using the screen.','music')
U('Fill in a form','Sign me up for the walk. Size M.','Fills in the fields one after the other, and checks that nothing you told it is missing.','Twice before private details, such as your phone number, go to a website.','form')
U('Play a game','Solve today’s Wordle. Don’t look up the answer.','Plays and looks at the result after each move. Moves in a game aren’t asked about.','Only if it costs money or shares something.','','It can misread colours. If a guess looks wrong, tell it to look again.')
U('Not fall for tricks','When does the toy train run again? Look on this news page.','Pages can hold text that tries to give an AI orders, such as “press this button to donate”. Juno reads it as text, tells you, and goes on with your question.','If something would cost money: twice, whoever had the idea.','trick')
U('Voice control at the laptop','(Super + Alt + O) Scroll down. Open Edge. Click the second result.','OpenSky listens while its bar is open, and does it at once.','Before it sends, buys or deletes.')

C('Files and documents')
U('Make a document','Make a Word document about these three gifts, with pictures, prices and links.','Word, PDF, PowerPoint or Excel. Before it is done, Juno reads its screenshots again and compares prices and links.','Once, before the file is saved.','doc')
U('Draw a chart','Show me the sales of the last six months.','As a card in the chat, or as a picture for a document: lines, bars, points, pies.','Nothing for a card.','chart')
U('Sum up something long','Sum up this report in ten lines, and tell me what I have to decide.','Reads all of it, also on several rounds, and keeps the facts in a working file.','Nothing.','sum')
U('Write notes','Make a note of what we have to buy.','Writes a plain text file into Documents and gives it to you.','Once, before the file is saved.')
U('Tidy up files','Put all PDFs from Downloads into folders by month.','Shows what it wants to move. It never replaces a file, and deleting means the trash.','Once for moving, twice for deleting.')
U('Move files between phone and laptop','Send me the report on my phone.','In full size, checked piece by piece. From the phone: **+**, then **Add files**.','Twice, if the file seems to hold keys or bank details.')
U('Look for a job','Compare my resume with this job page and tell me what is missing.','Puts what the page asks for next to what your resume says.','Nothing. Sending an application is asked twice.','job','Juno should never add something to your resume that isn’t true.')

C('Programming')
U('Find and fix a mistake','The cart shows the wrong total when I remove something. Fix it.','Reads the project, finds the place, and shows each change before it is made.','Before each change and command, unless you turn that off for the task.','code')
U('Plan first, change nothing','(Switch on **Plan only**.) How would you add a login?','Reads and explains, without touching a file.','Nothing.')
U('Share a terminal','Run the tests, then start the shop so that I can try it.','A real terminal that both of you type in. A server keeps running in it. Passwords are only for you to type.','Before each command that changes something. `sudo` always twice.','shell')
U('Have Juno improve itself','Improve this setup. (In Code, with the folder QwenSetup)','Looks at what went wrong lately, changes one thing, tests it, and asks before it goes live. `qwen-self undo` goes back.','Before it goes live. Safety rules can only be changed by you, in a terminal.')

C('Pictures and videos')
U('Paint a picture','Paint a red bicycle leaning on a blue wall, in the morning light.','The language model makes room for the image model, which paints the picture in about ten seconds.','Once, before it switches.','image')
U('Change a picture','Make the wall green.','Works out whether you mean a change or a new picture, and changes only that. Also with your own photo.','Once, before it switches.','paint','The scene and the percentage follow the image model’s real progress.')
U('Make a short video','Let the bicycle roll slowly down the street.','Two seconds in about two minutes, or five seconds in about sixteen.','Once, and you choose the length.')

C('Making it yours')
U('Set it up for you','(**Settings**)','How long chats may get, which model is loaded, which one starts with the laptop, new models from Hugging Face, your phones, and a test bench that shows how well a model uses the screen.','Before it deletes a model.','limits')
U('Change the style of the answers','(Under the message box: the model’s name)','Creative for ideas, Precise for facts, Balanced for the rest. Each chat keeps its own.','Nothing.')
U('Use a large online model for once','(**Settings**, **Add a key**)','With your own key you can use Claude, OpenAI and others in a chat. That chat then leaves your laptop, and costs money.','Twice in each chat.')

C('What has been tried, and what to check yourself')
P('Honest to the end: not everything in here has been used for real.')
H('Done for real')
L('Searching for gifts and comparing them, with cards and links','Messages on Teams to people on a list','A song, a word game and web pages on the screen','Pictures, with their progress','Documents, notes, and finding earlier chats','The shared shell, with the real model')
H('Only tried with examples so far')
L('Videos started from the phone','Moving files with the real model','The shell in Code mode, in the apps','OpenSky with a model that isn’t Qwen','A whole round of “Improve this setup” by the model alone')
H('Better check it yourself')
L('**Prices, dates and names**, before you pay or send. Juno reads them off a picture.','**The first message** of a list, because its text goes to everybody.','**Facts that matter**, such as health, law or money. A local model can be wrong and sound sure.','**What it says it did.** Look at the steps above the answer if it is important.')
E.append(f'<p>{COUNT[0]} uses, with {sum(1 for x in E if "uc pic" in x)} example pictures. Made on 30 December 2026, for phone app 5.5.</p></section>')

i=src.index("CSS='''"); exec(src[i:src.index("star='<svg")])
CSS=CSS.replace('Juno: architecture guide','Juno: what it can do for you').replace('#c20,#c22{break-before:page;margin-top:0;padding-top:0;border:0}','#c4,#c10{break-before:page;margin-top:0;padding-top:0;border:0}')+'''.uc{break-inside:avoid;margin:0 0 13pt;padding-bottom:11pt;border-bottom:1px solid #e0e5e3}.uc h3{margin:0 0 4pt}.uc p{margin:0 0 4.500pt}.uc.pic{display:grid;grid-template-columns:43% 1fr;gap:14pt;align-items:start}.uc img{width:100%;border-radius:7px;border:1px solid #c9d4d1}.say{color:#1d6b70;font-size:11pt;line-height:1.4}.ask{font-size:9.6pt}.tip{background:#faf3e1;border-radius:5px;padding:5pt 8pt;font-size:9.4pt}'''
rest=src[src.index("star='<svg"):].replace('Juno-architecture.pdf','Juno-use-cases.pdf').replace('FIRST','10**6').replace('<h1>Juno architecture guide</h1><p>How a private AI assistant on one laptop thinks, sees, clicks, asks and remembers, and why it is built that way.</p>','<h1>What Juno can do for you</h1><p>Every use we found, with something to say, what happens, and an example of how it looks.</p>').replace('<title>Juno architecture guide','<title>What Juno can do for you').replace('29 December 2026','30 December 2026')
exec(rest)
