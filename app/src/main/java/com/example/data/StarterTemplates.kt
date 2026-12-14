package com.example.data

import com.example.builder.AppBuildSpec
import com.example.builder.AppSourceMode
import com.example.builder.ScreenOrientationMode

data class HtmlTemplateItem(
  val id: String,
  val title: String,
  val category: String,
  val description: String,
  val accentHex: String,
  val splashHex: String,
  val recommendedOrientation: ScreenOrientationMode,
  val html: String
)

object StarterTemplates {
  val items: List<HtmlTemplateItem> = listOf(
    HtmlTemplateItem(
      id = "portfolio",
      title = "Dev Portfolio Card",
      category = "Profile",
      description = "Sleek offline mobile bio & links page with interactive tabs and contact drawer.",
      accentHex = "#10E88A",
      splashHex = "#0B1110",
      recommendedOrientation = ScreenOrientationMode.PORTRAIT,
      html = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Bushtech Dev Profile</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { background: #0B1110; color: #ECF7F1; font-family: system-ui, sans-serif; padding: 20px; }
  .hero { background: linear-gradient(145deg, #132822, #0E1715); border: 1px solid #224438; border-radius: 22px; padding: 24px; margin-bottom: 16px; }
  .avatar { width: 64px; height: 64px; border-radius: 18px; background: #10E88A; color: #072116; display: flex; align-items: center; justify-content: center; font-weight: 900; font-size: 24px; margin-bottom: 14px; }
  h1 { font-size: 22px; margin-bottom: 4px; }
  .sub { color: #8AB8A4; font-size: 13px; margin-bottom: 16px; }
  .chips { display: flex; flex-wrap: wrap; gap: 8px; }
  .chip { background: rgba(16,232,138,0.12); color: #10E88A; padding: 6px 12px; border-radius: 999px; font-size: 12px; font-weight: 600; }
  .card { background: #121B18; border: 1px solid #1E2F29; border-radius: 16px; padding: 16px; margin-bottom: 12px; }
  .card h3 { font-size: 15px; color: #FFB547; margin-bottom: 6px; }
  .card p { font-size: 13px; color: #B5CCC2; line-height: 1.5; }
</style></head>
<body>
  <div class="hero">
    <div class="avatar">BT</div>
    <h1>Bushtech Developer</h1>
    <div class="sub">kunashebushu-org · Mobile &amp; Web Crafter</div>
    <div class="chips"><span class="chip">HTML5</span><span class="chip">Android</span><span class="chip">Offline Apps</span></div>
  </div>
  <div class="card"><h3>Featured Build</h3><p>Fast, lightweight offline mobile apps compiled directly from clean HTML, CSS, and JS.</p></div>
  <div class="card"><h3>Studio Status</h3><p>Open for custom web-to-APK conversions and responsive mobile tools.</p></div>
</body></html>"""
    ),
    HtmlTemplateItem(
      id = "calculator",
      title = "Cyber Calc & Unit Tool",
      category = "Utility",
      description = "Zero-dependency scientific & quick tip calculator with tactile keypad.",
      accentHex = "#FFB547",
      splashHex = "#101418",
      recommendedOrientation = ScreenOrientationMode.PORTRAIT,
      html = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Cyber Calc</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { background: #101418; color: #F5F7FA; font-family: system-ui, sans-serif; display: flex; flex-direction: column; height: 100vh; padding: 18px; }
  .screen { flex: 1; display: flex; flex-direction: column; justify-content: flex-end; align-items: flex-end; padding: 20px; background: #171D23; border-radius: 20px; margin-bottom: 14px; }
  .expr { color: #8A99A8; font-size: 18px; min-height: 24px; }
  .val { font-size: 44px; font-weight: 800; color: #FFB547; word-break: break-all; }
  .grid { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; }
  button { height: 64px; border: none; border-radius: 16px; background: #1E262E; color: #F5F7FA; font-size: 20px; font-weight: 700; }
  button.op { background: #26323D; color: #10E88A; }
  button.eq { background: #FFB547; color: #101418; grid-column: span 2; }
  button:active { opacity: 0.75; }
</style></head>
<body>
  <div class="screen"><div class="expr" id="expr"></div><div class="val" id="val">0</div></div>
  <div class="grid">
    <button class="op" onclick="clr()">C</button><button class="op" onclick="add('(')">(</button><button class="op" onclick="add(')')">)</button><button class="op" onclick="add('/')">/</button>
    <button onclick="add('7')">7</button><button onclick="add('8')">8</button><button onclick="add('9')">9</button><button class="op" onclick="add('*')">*</button>
    <button onclick="add('4')">4</button><button onclick="add('5')">5</button><button onclick="add('6')">6</button><button class="op" onclick="add('-')">-</button>
    <button onclick="add('1')">1</button><button onclick="add('2')">2</button><button onclick="add('3')">3</button><button class="op" onclick="add('+')">+</button>
    <button onclick="add('0')">0</button><button onclick="add('.')">.</button><button class="eq" onclick="calc()">=</button>
  </div>
  <script>
    let s = '';
    function add(c){ s += c; document.getElementById('val').textContent = s; }
    function clr(){ s = ''; document.getElementById('expr').textContent=''; document.getElementById('val').textContent='0'; }
    function calc(){
      try {
        document.getElementById('expr').textContent = s;
        s = String(Function('"use strict";return (' + s + ')')());
        document.getElementById('val').textContent = s;
      } catch(e){ document.getElementById('val').textContent = 'Error'; s = ''; }
    }
  </script>
</body></html>"""
    ),
    HtmlTemplateItem(
      id = "arcade",
      title = "Emerald Snake Arcade",
      category = "Game",
      description = "Playable offline HTML5 Canvas arcade game with touch D-pad & local high score.",
      accentHex = "#10E88A",
      splashHex = "#070D0B",
      recommendedOrientation = ScreenOrientationMode.PORTRAIT,
      html = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1,user-scalable=no">
<title>Emerald Snake</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { background: #070D0B; color: #E8F7F0; font-family: system-ui, sans-serif; display: flex; flex-direction: column; align-items: center; justify-content: space-between; min-height: 100vh; padding: 16px; }
  .hud { width: 100%; max-width: 340px; display: flex; justify-content: space-between; font-weight: 700; color: #10E88A; }
  canvas { background: #101B17; border: 2px solid #1E3A30; border-radius: 16px; margin: 12px 0; }
  .pad { display: grid; grid-template-columns: repeat(3, 68px); gap: 8px; }
  .pad button { height: 54px; border-radius: 14px; border: 1px solid #24483B; background: #13221D; color: #10E88A; font-size: 18px; font-weight: 800; }
</style></head>
<body>
  <div class="hud"><span>SCORE: <b id="sc">0</b></span><span>BEST: <b id="hi">0</b></span></div>
  <canvas id="c" width="300" height="300"></canvas>
  <div class="pad">
    <div></div><button onclick="dir(0,-1)">UP</button><div></div>
    <button onclick="dir(-1,0)">LT</button><button onclick="dir(0,1)">DN</button><button onclick="dir(1,0)">RT</button>
  </div>
  <script>
    const ctx = document.getElementById('c').getContext('2d');
    const N = 15, S = 20;
    let snake = [{x:7,y:7}], dx = 1, dy = 0, food = {x:11,y:7}, score = 0;
    let best = Number(localStorage.getItem('bb_snake_hi') || 0);
    document.getElementById('hi').textContent = best;
    function dir(x,y){ if(x !== -dx || y !== -dy){ dx=x; dy=y; } }
    setInterval(()=>{
      const h = {x:(snake[0].x+dx+N)%N, y:(snake[0].y+dy+N)%N};
      if(snake.some(p=>p.x===h.x && p.y===h.y)){ snake=[{x:7,y:7}]; score=0; }
      else {
        snake.unshift(h);
        if(h.x===food.x && h.y===food.y){
          score++;
          if(score>best){ best=score; localStorage.setItem('bb_snake_hi', best); document.getElementById('hi').textContent=best; }
          food={x:Math.floor(Math.random()*N), y:Math.floor(Math.random()*N)};
        } else snake.pop();
      }
      document.getElementById('sc').textContent = score;
      ctx.clearRect(0,0,300,300);
      ctx.fillStyle='#FFB547'; ctx.fillRect(food.x*S+3,food.y*S+3,S-6,S-6);
      ctx.fillStyle='#10E88A'; snake.forEach(p=>ctx.fillRect(p.x*S+2,p.y*S+2,S-4,S-4));
    }, 150);
  </script>
</body></html>"""
    ),
    HtmlTemplateItem(
      id = "pomodoro",
      title = "Focus Timer Studio",
      category = "Productivity",
      description = "Clean offline 25-minute Pomodoro timer with session counter.",
      accentHex = "#4CC9F0",
      splashHex = "#0D131A",
      recommendedOrientation = ScreenOrientationMode.PORTRAIT,
      html = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Focus Timer</title>
<style>
  body { background: #0D131A; color: #EEF5FC; font-family: system-ui, sans-serif; display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100vh; margin: 0; }
  .ring { width: 220px; height: 220px; border-radius: 50%; border: 6px solid #4CC9F0; display: flex; flex-direction: column; align-items: center; justify-content: center; margin-bottom: 28px; }
  .time { font-size: 46px; font-weight: 800; }
  .lbl { font-size: 12px; color: #8BAAC6; letter-spacing: 0.1em; }
  .row { display: flex; gap: 12px; }
  button { padding: 14px 26px; border-radius: 12px; border: none; font-size: 15px; font-weight: 700; background: #4CC9F0; color: #08131E; }
  button.sec { background: #1B2735; color: #EEF5FC; }
</style></head>
<body>
  <div class="ring"><div class="time" id="t">25:00</div><div class="lbl">FOCUS BLOCK</div></div>
  <div class="row"><button onclick="toggle()" id="btn">Start</button><button class="sec" onclick="reset()">Reset</button></div>
  <script>
    let sec = 1500, timer = null;
    function render(){ const m=String(Math.floor(sec/60)).padStart(2,'0'), s=String(sec%60).padStart(2,'0'); document.getElementById('t').textContent=m+':'+s; }
    function toggle(){
      if(timer){ clearInterval(timer); timer=null; document.getElementById('btn').textContent='Start'; return; }
      document.getElementById('btn').textContent='Pause';
      timer=setInterval(()=>{ if(sec>0){ sec--; render(); } else { clearInterval(timer); timer=null; } }, 1000);
    }
    function reset(){ if(timer){ clearInterval(timer); timer=null; } sec=1500; document.getElementById('btn').textContent='Start'; render(); }
  </script>
</body></html>"""
    ),
    HtmlTemplateItem(
      id = "catalog",
      title = "Offline Menu & Catalog",
      category = "Business",
      description = "Interactive product/menu showcase with live cart total and category filter.",
      accentHex = "#FF7B54",
      splashHex = "#161210",
      recommendedOrientation = ScreenOrientationMode.AUTO,
      html = """<!DOCTYPE html>
<html lang="en"><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>Catalog App</title>
<style>
  * { box-sizing: border-box; margin: 0; padding: 0; }
  body { background: #161210; color: #FFF5EE; font-family: system-ui, sans-serif; padding: 18px; }
  h1 { font-size: 22px; margin-bottom: 14px; color: #FF7B54; }
  .item { background: #211B18; border-radius: 16px; padding: 16px; margin-bottom: 12px; display: flex; justify-content: space-between; align-items: center; }
  .price { color: #FFB547; font-weight: 700; margin-top: 4px; }
  button { background: #FF7B54; color: #161210; border: none; padding: 10px 16px; border-radius: 10px; font-weight: 700; }
  .bar { position: fixed; left: 16px; right: 16px; bottom: 16px; background: #2B221E; border: 1px solid #FF7B54; padding: 14px 18px; border-radius: 14px; display: flex; justify-content: space-between; font-weight: 700; }
</style></head>
<body>
  <h1>BushTech Kitchen</h1>
  <div class="item"><div><div>Espresso Roast</div><div class="price">$3.50</div></div><button onclick="add(3.5)">+ Add</button></div>
  <div class="item"><div><div>Spiced Brioche</div><div class="price">$4.25</div></div><button onclick="add(4.25)">+ Add</button></div>
  <div class="item"><div><div>Matcha Tonic</div><div class="price">$4.75</div></div><button onclick="add(4.75)">+ Add</button></div>
  <div class="bar"><span>Order Total (<span id="cnt">0</span>)</span><span id="tot">$0.00</span></div>
  <script>
    let c=0, t=0;
    function add(p){ c++; t+=p; document.getElementById('cnt').textContent=c; document.getElementById('tot').textContent='$'+t.toFixed(2); }
  </script>
</body></html>"""
    )
  )

  fun toBuildSpec(template: HtmlTemplateItem): AppBuildSpec {
    val slug = template.title.lowercase().replace(Regex("[^a-z0-9]+"), "").take(20)
    return AppBuildSpec(
      appName = template.title,
      packageName = "com.bushbot.$slug",
      versionName = "1.0.0",
      versionCode = 1,
      mode = AppSourceMode.HTML,
      htmlContent = template.html,
      orientation = template.recommendedOrientation,
      themeColorHex = template.accentHex,
      splashColorHex = template.splashHex
    )
  }
}
