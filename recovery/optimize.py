#!/usr/bin/env python3
"""Apply the 0.11 frontend performance patch to the extracted APK's assets/app.js.
Run: python recovery/optimize.py /path/to/extracted/assets/app.js
This is not the complete Android source and does not rebuild or sign the APK.
"""
import sys
from pathlib import Path
p=Path(sys.argv[1]);s=p.read_text()
changes=[
("function renderHome(){if(view!=='home')return;", "let homeFrame=0;function renderHome(){if(view!=='home'||homeFrame)return;homeFrame=requestAnimationFrame(()=>{homeFrame=0;drawHome()})}function drawHome(){if(view!=='home')return;"),
("'=w1080-h1080-l90-rj'", "(img.id==='cover'||img.id==='immersiveArt'?'=w720-h720-l90-rj':'=w256-h256-l85-rj')"),
("img.src=u};img.src=", "if(img.src!==u)img.src=u};img.src="),
("function recommend(){const seed=", "let recTimer=0;function recommend(){clearTimeout(recTimer);recTimer=setTimeout(runRecommend,350)}function runRecommend(){if(view!=='home'||(current&&!started&&!restored))return;const seed="),
("for(const [key,q] of seed){if(requested.has(key)||rec[key]&&Date.now()-rec[key].at<21600000)continue;requested.add(key);N?.recommend(key,q)}renderHome()", "const pending=seed.filter(([key])=>!requested.has(key)&&!(rec[key]&&Date.now()-rec[key].at<21600000));if(pending.length){const [key,q]=pending[0];requested.add(key);N?.recommend(key,q);if(pending.length>1)recTimer=setTimeout(runRecommend,600)}renderHome()"),
("function start(t){clearTimeout(warmTimer);", "function start(t){clearTimeout(warmTimer);clearTimeout(recTimer);"),
("Date.now()-lastSave>2000", "Date.now()-lastSave>8000"),
(".slice(0,3).map(t=>t.url)", ".slice(0,2).map(t=>t.url)")
]
for old,new in changes:
    if old not in s: raise SystemExit("Expected 0.11 source not found: "+old[:75])
    s=s.replace(old,new)
p.write_text(s)
print("Patched. Validate with node --check.")
