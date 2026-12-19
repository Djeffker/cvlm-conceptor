const { chromium } = require('playwright');
const { readFileSync } = require('node:fs');
const assert = require('node:assert/strict');
(async()=>{
 const browser=await chromium.launch({channel:'chrome',headless:true,args:['--no-sandbox']});
 const page=await browser.newPage({viewport:{width:393,height:873},deviceScaleFactor:1,isMobile:true,hasTouch:true,serviceWorkers:'block'});
 await page.route('https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css', r=>r.fulfill({contentType:'text/css',body:readFileSync('node_modules/bootstrap/dist/css/bootstrap.min.css')}));
 await page.route(/https:\/\/(?!cdn\.jsdelivr\.net\/npm\/bootstrap@5\.3\.3\/dist\/css\/bootstrap\.min\.css).*/,r=>r.abort());
 await page.addInitScript(()=>{
  const canvas=document.createElement('canvas');canvas.width=256;canvas.height=256;const ctx=canvas.getContext('2d');ctx.fillStyle='#87aacb';ctx.fillRect(0,0,256,256);ctx.fillStyle='#254777';ctx.beginPath();ctx.arc(128,96,60,0,Math.PI*2);ctx.fill();
  const cv={prenom:'Camille',nom:'EXEMPLE',email:'exemple@example.com',tel:'01 23 45 67 89',adresse:'10 rue Exemple',ville:'00000 Exemple',langues:'Anglais, Espagnol',permis:'Permis B',centresInteret:'Lecture, Sport, Cinéma, Musique',photo:canvas.toDataURL(),exps:Array.from({length:8},(_,i)=>({poste:'Poste de démonstration '+(i+1),ent:'Entreprise de démonstration, Ville de test',dates:'de juillet 2025 à août 2026',desc:'Participation aux missions quotidiennes de l’équipe\nAccueil et conseil personnalisé des personnes\nOrganisation et préparation des activités\nTravail en équipe et gestion des tâches'})),formations:[{diplome:'Diplôme général (sciences et techniques de gestion) option de démonstration',ecole:'Établissement de démonstration',annee:'2024'},{diplome:'Deuxième diplôme',ecole:'Établissement de démonstration',annee:'2021'}]};
  localStorage.setItem('cv-lettre-app-v1',JSON.stringify({cv,style:{layout:'barre'}}));
 });
 await page.goto('http://localhost:8765/');
 await page.locator('#doc-cv img.photo').waitFor();
 await page.emulateMedia({media:'print'});
 await page.evaluate(()=>window.dispatchEvent(new Event('beforeprint')));
 const result=await page.locator('#doc-cv').evaluate(d=>{
  const r=e=>e.getBoundingClientRect();const wrap=d.querySelector('.wrap'),main=d.querySelector('.main');
  return {page:r(d).width,wrap:r(wrap).width,main:r(main).width,height:r(wrap).height,transform:getComputedStyle(wrap).transform,overflow:main.scrollWidth-main.clientWidth,items:main.querySelectorAll('.item').length,density:d.style.getPropertyValue('--print-density'),photo:d.querySelector('img.photo').naturalWidth};
 });
 console.log(JSON.stringify(result));
 assert(result.page>793&&result.page<795);assert(Math.abs(result.page-result.wrap)<1);assert(result.main>530);assert(result.transform==='none');assert(result.overflow<=1);assert(result.items===10);assert(result.photo>0);
 const pdf=await page.pdf({path:'test-print.pdf',printBackground:true,preferCSSPageSize:true});
 const pages=Buffer.from(pdf).toString('latin1').match(/\/Type\s*\/Page\b/g)?.length||0;
 console.log('PDF pages:',pages);assert.equal(pages,1);
 await browser.close();
})().catch(err=>{console.error(err);process.exit(1)});
