const LINKS = [
  ['Source code', 'https://github.com/Deep-Saha1925/Kharcha'],
  ['Report a problem', 'https://github.com/Deep-Saha1925/Kharcha/issues'],
  ['API status', 'https://kharcha-aznf.onrender.com/actuator/health'],
];

export default function Footer() {
  return (
    <footer className="footer">
      {LINKS.map(([label, href]) => (
        <a key={href} href={href} target="_blank" rel="noreferrer">
          {label}
        </a>
      ))}
    </footer>
  );
}
