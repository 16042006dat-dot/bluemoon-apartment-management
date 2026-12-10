/**
 * Phối cảnh kiến trúc chung cư hạng sang BlueMoon về đêm (5-Star Hospitality Edition):
 * - Bầu trời Midnight Obsidian & Deep Royal Navy với sao vàng Champagne
 * - Tháp đôi Penthouse mặt kính viền đồng xước (Brushed Brass) sáng đèn vàng ấm
 * - Hồ nước vô cực phản chiếu ánh trăng bạc & ánh đèn vàng ở đường chân trời
 */
function BlueMoonBackdrop() {
  const skyStars = [
    [7, 11, 2], [16, 22, 1.5], [25, 8, 2.2], [35, 19, 1.4], [46, 9, 1.8],
    [56, 16, 2], [67, 7, 1.6], [78, 12, 2.5], [89, 18, 1.7], [94, 9, 2],
    [12, 39, 1.4], [29, 34, 1.8], [50, 28, 1.5], [70, 32, 2], [86, 38, 1.6],
  ];

  return (
    <div
      aria-hidden="true"
      style={{
        position: 'absolute',
        inset: 0,
        overflow: 'hidden',
        pointerEvents: 'none',
        zIndex: 1,
      }}
    >
      {/* Champagne-gold & silver celestial glow behind the right hero */}
      <div
        style={{
          position: 'absolute',
          top: '-18%',
          right: '-6%',
          width: '60vw',
          height: '60vw',
          maxWidth: 780,
          maxHeight: 780,
          borderRadius: '50%',
          background:
            'radial-gradient(circle, rgba(212, 175, 55, 0.16) 0%, rgba(147, 197, 253, 0.12) 38%, transparent 72%)',
        }}
      />

      {/* Subtle golden celestial arcs */}
      <svg
        viewBox="0 0 1440 800"
        preserveAspectRatio="xMidYMid slice"
        style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', opacity: 0.35 }}
      >
        <path
          d="M 520 -40 Q 980 220 1500 120"
          fill="none"
          stroke="#F3E5AB"
          strokeWidth="0.9"
          strokeDasharray="4 6"
        />
        <path d="M 640 -20 Q 1060 300 1480 260" fill="none" stroke="#D4AF37" strokeWidth="0.6" strokeOpacity="0.55" />
      </svg>

      {/* Twinkling golden starfield */}
      {skyStars.map(([left, top, size], i) => (
        <span
          key={i}
          className="bm-star"
          style={{
            left: `${left}%`,
            top: `${top}%`,
            width: size,
            height: size,
            animationDelay: `${(i % 5) * 0.7}s`,
          }}
        />
      ))}

      {/* Luxury Apartment Towers + Reflective Infinity Water Courtyard (framed cleanly along bottom horizon) */}
      <svg
        viewBox="0 0 1440 400"
        preserveAspectRatio="xMidYMax slice"
        style={{
          position: 'absolute',
          bottom: 0,
          left: 0,
          width: '100%',
          height: '28%',
          minHeight: 150,
          maxHeight: 240,
          opacity: 0.88,
        }}
      >
        <defs>
          <linearGradient id="bmTowerBack" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#102746" stopOpacity="0.82" />
            <stop offset="100%" stopColor="#050F1E" stopOpacity="0.98" />
          </linearGradient>
          <linearGradient id="bmTowerFront" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#15325A" stopOpacity="0.95" />
            <stop offset="100%" stopColor="#040C18" stopOpacity="1" />
          </linearGradient>
          <linearGradient id="bmWater" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#0B1E38" stopOpacity="0.92" />
            <stop offset="100%" stopColor="#030912" stopOpacity="1" />
          </linearGradient>
          <linearGradient id="bmGoldRim" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#F3E5AB" stopOpacity="0.7" />
            <stop offset="100%" stopColor="#D4AF37" stopOpacity="0.12" />
          </linearGradient>
        </defs>

        {/* Distant luxury skyline */}
        <path
          d="M0 325V230H80V188H145V228H215V160H290V215H360V178H430V242H520V192H610V235H700V162H780V220H860V125H945V208H1020V145H1105V198H1180V108H1275V195H1355V155H1440V325Z"
          fill="url(#bmTowerBack)"
        />

        {/* Foreground Penthouse Twin Towers */}
        <rect x="820" y="108" width="98" height="217" rx="3" fill="url(#bmTowerFront)" />
        <rect x="935" y="145" width="76" height="180" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1032" y="72" width="118" height="253" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1168" y="122" width="94" height="203" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1280" y="165" width="84" height="160" rx="3" fill="url(#bmTowerFront)" />
        <rect x="35" y="205" width="86" height="120" rx="3" fill="url(#bmTowerFront)" opacity="0.55" />

        {/* Brushed Champagne Gold architectural crown & vertical mullions */}
        <line x1="1032" y1="72" x2="1150" y2="72" stroke="#E5C158" strokeWidth="2" />
        <line x1="1033" y1="72" x2="1033" y2="325" stroke="url(#bmGoldRim)" strokeWidth="1.5" />
        <line x1="820" y1="108" x2="918" y2="108" stroke="#D4AF37" strokeWidth="1.6" />
        <line x1="821" y1="108" x2="821" y2="325" stroke="url(#bmGoldRim)" strokeWidth="1.3" />
        <line x1="1168" y1="122" x2="1262" y2="122" stroke="#D4AF37" strokeWidth="1.4" />

        {/* Warm champagne & amber apartment lights */}
        {[
          [840, 130], [866, 130], [890, 152], [840, 174], [866, 196], [890, 218], [840, 240],
          [952, 166], [978, 188], [952, 210], [978, 232],
          [1052, 96], [1082, 96], [1114, 96], [1052, 122], [1114, 122], [1082, 148],
          [1052, 174], [1082, 174], [1114, 200], [1052, 226], [1114, 252], [1082, 278],
          [1188, 146], [1220, 146], [1188, 174], [1220, 202], [1188, 230],
          [1300, 188], [1328, 214], [1300, 240],
        ].map(([x, y], idx) => (
          <rect
            key={idx}
            x={x}
            y={y}
            width="15"
            height="6.5"
            rx="1.5"
            fill={idx % 3 === 0 ? '#F3E5AB' : '#D4AF37'}
            fillOpacity={idx % 2 === 0 ? '0.62' : '0.36'}
          />
        ))}

        {/* Calm Reflective Infinity Water Courtyard */}
        <rect x="0" y="325" width="1440" height="75" fill="url(#bmWater)" />
        <line x1="0" y1="325" x2="1440" y2="325" stroke="#D4AF37" strokeOpacity="0.35" strokeWidth="1" />

        {/* Soft moonlight & golden reflections on the water */}
        {[
          [845, 340, 62], [1048, 338, 88], [1062, 352, 64], [1075, 366, 44],
          [1190, 344, 58], [1202, 358, 36], [956, 348, 42], [1302, 346, 46],
        ].map(([x, y, w], idx) => (
          <rect
            key={idx}
            x={x}
            y={y}
            width={w}
            height="2.5"
            rx="1.5"
            fill={idx % 2 === 0 ? '#F3E5AB' : '#93C5FD'}
            fillOpacity="0.28"
          />
        ))}
      </svg>
    </div>
  );
}

export default BlueMoonBackdrop;
