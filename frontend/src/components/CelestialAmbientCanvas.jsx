/**
 * Nền Quỹ Đạo & Bụi Ánh Trăng (BlueMoon Celestial):
 * - Các đường cong quỹ đạo vàng Champagne siêu mảnh ở góc viền nền (đồng bộ logo & Mặt Trăng BlueMoon)
 * - Hạt bụi ánh trăng trôi chậm dọc viền ngoài, giữ vùng trung tâm sạch sẽ để bảng số liệu luôn sắc nét
 * - Tự động thích ứng cho cả Chế độ Sáng (Ivory) và Chế độ Tối (Midnight Moonlight)
 */
const PERIMETER_PARTICLES = [
  { left: '4%', top: '14%', size: 3.5, delay: '0s', duration: '9s' },
  { left: '9%', top: '38%', size: 2.5, delay: '1.8s', duration: '11s' },
  { left: '3%', top: '68%', size: 3, delay: '3.2s', duration: '10s' },
  { left: '12%', top: '86%', size: 4, delay: '0.9s', duration: '12s' },
  { left: '22%', top: '94%', size: 2.5, delay: '4.1s', duration: '9.5s' },
  { left: '84%', top: '8%', size: 3.5, delay: '1.2s', duration: '10.5s' },
  { left: '93%', top: '19%', size: 4.2, delay: '2.6s', duration: '12.5s' },
  { left: '96%', top: '44%', size: 2.8, delay: '0.5s', duration: '9.2s' },
  { left: '91%', top: '74%', size: 3.6, delay: '3.8s', duration: '11.5s' },
  { left: '95%', top: '89%', size: 2.6, delay: '1.9s', duration: '10s' },
  { left: '72%', top: '95%', size: 3, delay: '2.2s', duration: '11s' },
  { left: '48%', top: '5%', size: 2.4, delay: '4.5s', duration: '10.8s' },
];

function CelestialAmbientCanvas() {
  return (
    <div className="bm-ambient-canvas" aria-hidden="true">
      {/* Subtle corner moonlight aura */}
      <div className="bm-celestial-corner-tr" />
      <div className="bm-celestial-corner-bl" />

      {/* Ultra-fine Champagne Gold orbital arcs framing the perimeter */}
      <svg
        viewBox="0 0 1440 900"
        preserveAspectRatio="xMidYMid slice"
        style={{ position: 'absolute', inset: 0, width: '100%', height: '100%' }}
      >
        {/* Top-right sweeping orbital rings */}
        <g className="bm-celestial-arc-slow" style={{ transformOrigin: '1320px 110px' }}>
          <ellipse
            cx="1320"
            cy="110"
            rx="420"
            ry="155"
            fill="none"
            stroke="var(--bm-orbit-stroke)"
            strokeWidth="1"
            transform="rotate(-18 1320 110)"
          />
          <ellipse
            cx="1320"
            cy="110"
            rx="540"
            ry="205"
            fill="none"
            stroke="var(--bm-orbit-stroke-soft)"
            strokeWidth="0.9"
            strokeDasharray="5 9"
            transform="rotate(-14 1320 110)"
          />
          <circle cx="945" cy="182" r="3" fill="var(--bm-dust-color)" />
        </g>

        {/* Bottom-left sweeping orbital rings */}
        <g className="bm-celestial-arc-reverse" style={{ transformOrigin: '140px 830px' }}>
          <ellipse
            cx="140"
            cy="830"
            rx="460"
            ry="165"
            fill="none"
            stroke="var(--bm-orbit-stroke)"
            strokeWidth="1"
            transform="rotate(16 140 830)"
          />
          <ellipse
            cx="140"
            cy="830"
            rx="590"
            ry="220"
            fill="none"
            stroke="var(--bm-orbit-stroke-soft)"
            strokeWidth="0.85"
            strokeDasharray="4 10"
            transform="rotate(12 140 830)"
          />
          <circle cx="568" cy="798" r="2.6" fill="var(--bm-dust-color)" />
        </g>

        {/* Delicate 4-point celestial sparkles in outer corners */}
        <path
          d="M1355 82L1357.5 89.5L1365 92L1357.5 94.5L1355 102L1352.5 94.5L1345 92L1352.5 89.5Z"
          fill="var(--bm-dust-color)"
          opacity="0.72"
        />
        <path
          d="M78 820L80 826L86 828L80 830L78 836L76 830L70 828L76 826Z"
          fill="var(--bm-dust-color)"
          opacity="0.65"
        />
      </svg>

      {/* Gently drifting moonlight dust particles along edges */}
      {PERIMETER_PARTICLES.map((p, idx) => (
        <span
          key={idx}
          className="bm-celestial-dust"
          style={{
            left: p.left,
            top: p.top,
            width: p.size,
            height: p.size,
            animationDelay: p.delay,
            animationDuration: p.duration,
          }}
        />
      ))}
    </div>
  );
}

export default CelestialAmbientCanvas;
