/** La muraille : une barre de herse par ouverture permise, pâle s'il en reste. */
function dessin(total,reste){
  const n=total<1||total>14?7:total,pas=56/(n+1);let b="";
  for(let i=0;i<n;i++){const x=22+pas*(i+1);const p=n===total?i<reste:reste>0;
    b+=`<path d="M${x} 28V94" stroke="${p?"#e8e0d0":"#4a443e"}" stroke-width="${Math.min(4,pas*.5)}"/>`}
  return `<svg viewBox="0 0 100 98" aria-hidden="true"><defs><clipPath id="a"><path d="M22 98V58a28 28 0 0 1 56 0v40z"/></clipPath></defs>
  <path fill="#26231f" d="M4 98V8h16v12h9.3V8h16v12h9.4V8h16v12H80V8h16v90z"/><path fill="#0e0d0c" d="M22 98V58a28 28 0 0 1 56 0v40z"/>
  <g clip-path="url(#a)"><path d="M22 50h56M22 68h56M22 86h56" stroke="#4a443e" stroke-width="1.6"/>${b}</g></svg>`}
