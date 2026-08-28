import { writeFileSync, mkdirSync } from 'node:fs';

function buildPdf(textOps) {
  const stream = `BT\n${textOps}\nET`;
  const objs = [
    '<< /Type /Catalog /Pages 2 0 R >>',
    '<< /Type /Pages /Kids [3 0 R] /Count 1 >>',
    '<< /Type /Page /Parent 2 0 R /Resources << /Font << /F1 5 0 R /F2 6 0 R >> >> /Contents 4 0 R >>',
    `<< /Length ${stream.length} >>\nstream\n${stream}\nendstream`,
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>',
    '<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>',
  ];
  let pdf = '%PDF-1.4\n';
  const offsets = [];
  objs.forEach((obj, i) => {
    offsets.push(pdf.length);
    pdf += `${i + 1} 0 obj\n${obj}\nendobj\n`;
  });
  const xref = pdf.length;
  pdf += `xref\n0 ${objs.length + 1}\n0000000000 65535 f \n`;
  for (const off of offsets) pdf += `${String(off).padStart(10, '0')} 00000 n \n`;
  pdf += `trailer\n<< /Size ${objs.length + 1} /Root 1 0 R >>\nstartxref\n${xref}\n%%EOF`;
  return Buffer.from(pdf, 'binary');
}

const outDir = 'backend/src/test/resources/samples';
mkdirSync(outDir, { recursive: true });
const ops =
  'BT /F2 24 Tf 50 750 Td (Sample Heading) Tj ET\n' +
  'BT /F1 11 Tf 50 700 Td (This is a body paragraph for pdf2md testing.) Tj ET';
writeFileSync(`${outDir}/basic.pdf`, buildPdf(ops));
writeFileSync(`${outDir}/empty.pdf`, buildPdf(''));
console.log('samples written');
