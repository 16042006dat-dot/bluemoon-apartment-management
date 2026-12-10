/**
 * Phông nền kiến trúc chung cư cao cấp dưới bầu trời đêm ánh trăng BlueMoon.
 * Tối ưu hiệu năng bằng SVG + CSS gradient, sắc nét trên mọi màn hình (không có chữ/watermark).
 */
function BlueMoonBackdrop() {
  const skyStars = [
    [6, 12, 2], [14, 24, 1.5], [22, 9, 2.2], [31, 18, 1.4], [42, 8, 1.8],
    [54, 15, 2], [63, 7, 1.5], [76, 11, 2.5], [88, 19, 1.6], [93, 9, 2],
    [11, 42, 1.4], [27, 36, 1.8], [48, 29, 1.5], [68, 34, 2], [85, 40, 1.6],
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
      {/* Moonlight atmospheric glow */}
      <div
        style={{
          position: 'absolute',
          top: '-18%',
          right: '-8%',
          width: '62vw',
          height: '62vw',
          maxWidth: 780,
          maxHeight: 780,
          borderRadius: '50%',
          background: 'radial-gradient(circle, rgba(87, 214, 255, 0.2) 0%, rgba(22, 119, 255, 0.08) 45%, transparent 72%)',
        }}
      />

      {/* Twinkling starfield */}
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

      {/* Luxury Apartment Towers Architectural Skyline */}
      <svg
        viewBox="0 0 1440 360"
        preserveAspectRatio="xMidYMax slice"
        style={{
          position: 'absolute',
          bottom: 0,
          left: 0,
          width: '100%',
          height: '42%',
          minHeight: 220,
        }}
      >
        <defs>
          <linearGradient id="bm-tower-back" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#0D2C52" stopOpacity="0.82" />
            <stop offset="100%" stopColor="#041222" stopOpacity="0.98" />
          </linearGradient>
          <linearGradient id="bm-tower-front" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#123866" stopOpacity="0.92" />
            <stop offset="100%" stopColor="#030E1C" stopOpacity="1" />
          </linearGradient>
          <linearGradient id="bm-mist" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#57D6FF" stopOpacity="0" />
            <stop offset="65%" stopColor="#0B2545" stopOpacity="0.45" />
            <stop offset="100%" stopColor="#041120" stopOpacity="0.95" />
          </linearGradient>
        </defs>

        {/* Distant skyline silhouette */}
        <path
          d="M0 360V240H70V190H130V235H190V155H265V220H320V175H395V250H470V195H545V245H640V165H720V230H805V130H890V215H960V150H1045V210H1120V110H1215V200H1285V160H1365V220H1440V360Z"
          fill="url(#bm-tower-back)"
        />

        {/* Foreground luxury high-rise towers */}
        <rect x="780" y="120" width="95" height="240" rx="4" fill="url(#bm-tower-front)" />
        <rect x="895" y="155" width="76" height="205" rx="4" fill="url(#bm-tower-front)" />
        <rect x="995" y="88" width="112" height="272" rx="4" fill="url(#bm-tower-front)" />
        <rect x="1130" y="135" width="90" height="225" rx="4" fill="url(#bm-tower-front)" />
        <rect x="1240" y="175" width="84" height="185" rx="4" fill="url(#bm-tower-front)" />
        <rect x="40" y="210" width="82" height="150" rx="4" fill="url(#bm-tower-front)" opacity="0.65" />
        <rect x="140" y="240" width="74" height="120" rx="4" fill="url(#bm-tower-front)" opacity="0.55" />

        {/* Subtle moonlight glass rim highlights */}
        <line x1="996" y1="88" x2="996" y2="360" stroke="#57D6FF" strokeOpacity="0.35" strokeWidth="1.5" />
        <line x1="781" y1="120" x2="781" y2="360" stroke="#DCE8F5" strokeOpacity="0.22" strokeWidth="1.2" />
        <line x1="1131" y1="135" x2="1131" y2="360" stroke="#57D6FF" strokeOpacity="0.25" strokeWidth="1.2" />

        {/* Warm golden illuminated apartment windows */}
        {[
          [800, 142], [824, 142], [848, 164], [800, 186], [824, 208], [848, 230], [800, 252],
          [912, 178], [936, 200], [912, 222], [936, 244],
          [1015, 112], [1042, 112], [1072, 112], [1015, 138], [1072, 138],
          [1042, 164], [1015, 190], [1042, 190], [1072, 216], [1015, 242], [1072, 268],
          [1150, 158], [1180, 158], [1150, 186], [1180, 214], [1150, 242],
          [1260, 198], [1288, 224], [1260, 250],
          [60, 234], [86, 258], [160, 264],
        ].map(([x, y], idx) => (
          <rect
            key={idx}
            x={x}
            y={y}
            width="14"
            height="7"
            rx="1.5"
            fill={idx % 3 === 0 ? '#FDE68A' : '#F59E0B'}
            fillOpacity={idx % 2 === 0 ? '0.78' : '0.48'}
          />
        ))}

        {/* Soft horizon mist */}
        <rect x="0" y="210" width="1440" height="150" fill="url(#bm-mist)" />
      </svg>
    </div>
  );
}

export default BlueMoonBackdrop;
