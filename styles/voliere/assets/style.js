// Le vocabulaire et les planches de Volière
const LATIN=["Poecile atricapillus","Turdus migratorius","Spinus tristis","Cyanocitta cristata","Cardinalis cardinalis","Bubo scandiacus","Sitta canadensis","Bubo virginianus","Archilochus colubris"];
/** Un barreau par ouverture : à l'encre devant l'oiseau s'il en reste, pâle derrière sinon. */
function dessin(total,reste){
  const n=total<1||total>14?7:total,b=["",""];
  for(let i=0;i<n;i++){const x=18+64*(i+1)/(n+1),p=n===total?i<reste:reste>0;
    b[+p]+=`<path stroke-width="${Math.min(2.4,64/(n+1)*.3)}" stroke="${p?"#2f352b":"#c9bfa5"}" d="M${x} 108V58C${x} 34 ${50+(x-50)*.55} 22 50 16"/>`}
  return `<svg viewBox="-6 0 122 138" aria-hidden="true"><g fill="none">${b[0]}</g><g transform="translate(26 62) scale(.55)">${PLANCHES.hote}</g>
  <g fill="none" stroke="#2f352b">${b[1]}<circle cx="50" cy="8" r="4" stroke-width="1.6"/><path stroke-width="2.4" d="M18 108V58C18 32 34 20 50 16C66 20 82 32 82 58V108"/>
  <path stroke-width="1.6" d="M18 58Q50 64 82 58M18 84Q50 90 82 84"/><path fill="#8a6a45" stroke-width="1.2" d="M12 107H88L85 116H15Z"/></g>${PLANCHES.feuillage}</svg>`}
const M={nom:"Volière",accord:"Il manque ton accord pour veiller sur la volière.",absent:"La volière est endormie.",
accroche:"Chaque app est un oiseau. C'est toi qui ouvres la cage.",premiere:"Installer ma première cage",aucune:"Aucune cage pour l'instant.",
apps:"Apps en cage",poser:"Installer la cage",posee:"La cage est installée.",retirer:"Retirer la cage",retiree:"Cage retirée",lobjet:"La cage",
idees:"Un livre, une sortie, un souper au resto.",
badges:"Mes oiseaux",
badge:(i,gagne)=>`<svg viewBox="-3 -2 90 82" aria-hidden="true">${PLANCHES.oiseaux[i][gagne?0:1]}</svg><i class="fig">Fig. ${i+1}. ${LATIN[i]}</i>`,
legende:(r,t)=>!t?"":t>14?`<p class="fig">Fig. 1. Ouvertures qui restent : ${r} sur ${t}.</p>`:`<p class="fig">Fig. 1. ${r>1?r+" barreaux intacts":r+" barreau intact"} sur ${t} : ${r>1?"les ouvertures qui restent":"l'ouverture qui reste"}.</p>`,
onglets:{auj:["Aujourd'hui",'<path d="M5 20V11a7 7 0 0 1 14 0v9M3 20h18M12 4V2M9.700 20V5M14.300 20V5"/>'],
portes:["Mes cages",'<path d="M4 6h16M4 12h16M4 18h16M8 4v4M15 10v4M10 16v4"/>'],
sem:["Semaine",'<path d="M12 21V8M12 14c-5 0-7-3-7-7 5 0 7 3 7 7zM12 11c0-4 2-7 7-8 0 5-2 8-7 8z"/>'],
rec:["Oiseaux",'<path d="M4 20 15 9M19 4c-7 0-12 4-12 10v3h3c6 0 10-5 9-13z"/>']}};
