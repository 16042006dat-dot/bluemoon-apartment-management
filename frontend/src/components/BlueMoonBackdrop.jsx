import { useEffect, useState } from 'react';

const SKY_PHASES = [
  {
    key: 'morning',
    sky: 'linear-gradient(180deg, #164E87 0%, #2E7BBF 38%, #6BB2E4 74%, #B5DBF4 100%)',
    aura: 'radial-gradient(circle, rgba(255, 250, 215, 0.72) 0%, rgba(253, 224, 130, 0.32) 40%, transparent 72%)',
    sunOpacity: 0.95,
    sunTop: '11%',
    sunRight: '18%',
    sunGradient: 'radial-gradient(circle, #FFFDF0 0%, #FDE68A 45%, rgba(251, 191, 36, 0.25) 75%, transparent 100%)',
    cloudFill: '#FFFFFF',
    cloudOpacity: 0.74,
    starOpacity: 0,
    windowOpacity: 0.14,
    lampOpacity: 0.16,
    headlightOpacity: 0.22,
    waterTop: '#235B8C',
    waterBottom: '#0C2540',
    towerBackTop: '#244A73',
    towerBackBottom: '#0E243D',
    towerFrontTop: '#1D4168',
    towerFrontBottom: '#0A1D33',
  },
  {
    key: 'afternoon',
    sky: 'linear-gradient(180deg, #1E1B4B 0%, #5E2B60 34%, #BC563D 68%, #F0A35E 100%)',
    aura: 'radial-gradient(circle, rgba(253, 186, 116, 0.56) 0%, rgba(234, 88, 12, 0.28) 45%, transparent 72%)',
    sunOpacity: 0.9,
    sunTop: '34%',
    sunRight: '14%',
    sunGradient: 'radial-gradient(circle, #FEF3C7 0%, #FB923C 52%, rgba(234, 88, 12, 0.22) 78%, transparent 100%)',
    cloudFill: '#FDE2C4',
    cloudOpacity: 0.6,
    starOpacity: 0.35,
    windowOpacity: 0.58,
    lampOpacity: 0.65,
    headlightOpacity: 0.65,
    waterTop: '#4A2B45',
    waterBottom: '#140E21',
    towerBackTop: '#2B2046',
    towerBackBottom: '#100C22',
    towerFrontTop: '#231A3C',
    towerFrontBottom: '#0B091A',
  },
  {
    key: 'night',
    sky: 'radial-gradient(circle at 76% 22%, #15345E 0%, #0B1E38 44%, #061121 80%, #030A14 100%)',
    aura: 'radial-gradient(circle, rgba(212, 175, 55, 0.22) 0%, rgba(147, 197, 253, 0.14) 44%, transparent 72%)',
    sunOpacity: 0,
    sunTop: '48%',
    sunRight: '12%',
    sunGradient: 'radial-gradient(circle, transparent 0%, transparent 100%)',
    cloudFill: '#CBD5E1',
    cloudOpacity: 0.22,
    starOpacity: 1,
    windowOpacity: 0.88,
    lampOpacity: 1,
    headlightOpacity: 1,
    waterTop: '#0B1E38',
    waterBottom: '#030912',
    towerBackTop: '#102746',
    towerBackBottom: '#050F1E',
    towerFrontTop: '#15325A',
    towerFrontBottom: '#040C18',
  },
];

const SKY_STARS = [
  [6, 11, 2], [14, 22, 1.5], [23, 8, 2.2], [33, 18, 1.4], [44, 9, 1.8],
  [54, 15, 2], [65, 7, 1.6], [76, 12, 2.5], [87, 18, 1.7], [93, 9, 2],
  [11, 37, 1.4], [28, 32, 1.8], [48, 26, 1.5], [69, 30, 2], [85, 36, 1.6],
  [39, 41, 1.5], [61, 39, 1.8], [79, 44, 1.4],
];

const SKY_CLOUDS = [
  { top: '9%', width: 175, duration: '42s', delay: '-5s' },
  { top: '21%', width: 130, duration: '54s', delay: '-24s' },
  { top: '14%', width: 110, duration: '36s', delay: '-16s' },
  { top: '31%', width: 150, duration: '48s', delay: '-33s' },
];

const WINDOWS = [
  [840, 130, 4.2], [866, 130, 6.1], [890, 152, 5.0], [840, 174, 7.2], [866, 196, 4.8], [890, 218, 5.6], [840, 240, 6.4],
  [952, 166, 5.4], [978, 188, 4.5], [952, 210, 6.8], [978, 232, 5.2],
  [1052, 96, 4.6], [1082, 96, 6.2], [1114, 96, 5.3], [1052, 122, 7.0], [1114, 122, 4.4], [1082, 148, 5.9],
  [1052, 174, 6.5], [1082, 174, 4.9], [1114, 200, 5.5], [1052, 226, 6.1], [1114, 252, 4.7], [1082, 272, 5.8],
  [1188, 146, 5.1], [1220, 146, 6.6], [1188, 174, 4.3], [1220, 202, 5.7], [1188, 230, 6.2],
  [1300, 188, 4.9], [1328, 214, 6.3], [1300, 240, 5.4],
  [58, 224, 5.2], [82, 248, 6.7], [218, 232, 5.8], [528, 230, 4.6], [625, 246, 6.0],
];

const STREET_LAMPS = [95, 245, 395, 545, 695, 845, 995, 1145, 1295];

const EASTBOUND_CARS = [
  { duration: '15s', delay: '0s', body: '#DCE8F5' },
  { duration: '21s', delay: '-7s', body: '#F3E5AB' },
  { duration: '18s', delay: '-13s', body: '#CBD5E1' },
];

const WESTBOUND_CARS = [
  { duration: '17s', delay: '-3s', body: '#E2E8F0' },
  { duration: '23s', delay: '-11s', body: '#F3E5AB' },
  { duration: '14s', delay: '-19s', body: '#CBD5E1' },
];

/**
 * Khung cảnh thành phố BlueMoon sống động tự động chuyển Sáng -> Chiều -> Tối (60fps GPU-accelerated):
 * - Bầu trời tự động chuyển màu liên tục (Sáng -> Chiều hoàng hôn -> Đêm trăng) không cần ấn tay
 * - Mặt trời mọc/lặn, mây trắng/vàng hồng trôi ngang, 2 máy bay bay lướt kèm vệt khói & đèn tín hiệu
 * - Đêm xuống: sao lấp lánh, sao băng, đèn cửa sổ căn hộ & đèn đường bật sáng, xe cộ chạy 2 làn trước hồ nước
 */
function BlueMoonBackdrop() {
  const [phaseIdx, setPhaseIdx] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setPhaseIdx((prev) => (prev + 1) % SKY_PHASES.length);
    }, 9000);
    return () => clearInterval(timer);
  }, []);

  const phase = SKY_PHASES[phaseIdx];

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
      {/* Automatic cross-fading Morning -> Afternoon -> Night sky layers */}
      {SKY_PHASES.map((p, idx) => (
        <div
          key={p.key}
          style={{
            position: 'absolute',
            inset: 0,
            background: p.sky,
            opacity: idx === phaseIdx ? 1 : 0,
            transition: 'opacity 2.8s ease-in-out',
          }}
        />
      ))}

      {/* Dynamic celestial aura */}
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
          background: phase.aura,
          transition: 'background 2.8s ease-in-out',
        }}
      />

      {/* Rising / Setting Sun Orb (visible in Morning & Afternoon) */}
      <div
        style={{
          position: 'absolute',
          top: phase.sunTop,
          right: phase.sunRight,
          width: 170,
          height: 170,
          borderRadius: '50%',
          background: phase.sunGradient,
          opacity: phase.sunOpacity,
          transition: 'opacity 2.8s ease-in-out, top 2.8s ease-in-out, right 2.8s ease-in-out',
        }}
      />

      {/* Layered Drifting SVG Clouds */}
      {SKY_CLOUDS.map((cloud, i) => (
        <svg
          key={i}
          className="bm-sky-cloud"
          viewBox="0 0 120 44"
          style={{
            top: cloud.top,
            left: 0,
            width: cloud.width,
            height: 'auto',
            opacity: phase.cloudOpacity,
            animationDuration: cloud.duration,
            animationDelay: cloud.delay,
            transition: 'opacity 2.6s ease-in-out',
          }}
        >
          <path
            d="M24 38H96C106 38 114 31 114 23C114 15.5 107.5 10 99.5 10C97.2 10 95 10.6 93 11.6C89.5 4.8 81.8 0 73 0C62.4 0 53.5 6.8 50.8 16C48.8 15 46.5 14.4 44 14.4C35.8 14.4 29.2 20.6 29 28.4C27.4 27.9 25.7 27.6 24 27.6C17.4 27.6 12 32.2 12 37.8C12 38 24 38 24 38Z"
            fill={phase.cloudFill}
            style={{ transition: 'fill 2.6s ease-in-out' }}
          />
        </svg>
      ))}

      {/* Airplane 1 (left -> right) with contrail & blinking navigation light */}
      <svg
        className="bm-plane-right"
        viewBox="0 0 130 28"
        style={{
          top: '18%',
          left: 0,
          width: 132,
          height: 28,
          animationDuration: '28s',
          animationDelay: '-4s',
        }}
      >
        <defs>
          <linearGradient id="bmLoginContrailR" x1="0%" y1="50%" x2="100%" y2="50%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.6" />
          </linearGradient>
        </defs>
        <line x1="0" y1="14" x2="94" y2="14" stroke="url(#bmLoginContrailR)" strokeWidth="1.8" strokeLinecap="round" />
        <path
          d="M94 13L104 13L108.5 6.8L111.2 6.8L108.6 13L117 13L120.5 10L122.4 10L120.8 14L122.4 18L120.5 18L117 15L108.6 15L111.2 21.2L108.5 21.2L104 15L94 15Z"
          fill="#F8FAFC"
          fillOpacity="0.94"
        />
        <circle className="bm-plane-beacon" cx="109" cy="14" r="1.9" fill="#EF4444" />
      </svg>

      {/* Airplane 2 (distant right -> left) */}
      <svg
        className="bm-plane-left"
        viewBox="0 0 110 24"
        style={{
          top: '30%',
          left: 0,
          width: 92,
          height: 20,
          animationDuration: '38s',
          animationDelay: '-21s',
        }}
      >
        <defs>
          <linearGradient id="bmLoginContrailL" x1="100%" y1="50%" x2="0%" y2="50%">
            <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0" />
            <stop offset="100%" stopColor="#FFFFFF" stopOpacity="0.45" />
          </linearGradient>
        </defs>
        <line x1="30" y1="12" x2="110" y2="12" stroke="url(#bmLoginContrailL)" strokeWidth="1.3" strokeLinecap="round" />
        <path
          d="M30 11.2L22 11.2L18.2 6.5L16 6.5L18 11.2L11.5 11.2L8.8 8.8L7.2 8.8L8.4 12L7.2 15.2L8.8 15.2L11.5 12.8L18 12.8L16 17.5L18.2 17.5L22 12.8L30 12.8Z"
          fill="#F1F5F9"
          fillOpacity="0.82"
        />
        <circle className="bm-plane-beacon" cx="18" cy="12" r="1.5" fill="#FDE047" />
      </svg>

      {/* Stars + Shooting star (appear at Sunset & Night) */}
      <div style={{ position: 'absolute', inset: 0, opacity: phase.starOpacity, transition: 'opacity 2.6s ease-in-out' }}>
        <span className="bm-shooting-star" style={{ top: '16%', right: '14%' }} />
        {SKY_STARS.map(([left, top, size], i) => (
          <span
            key={i}
            className="bm-star"
            style={{
              left: `${left}%`,
              top: `${top}%`,
              width: size,
              height: size,
              animationDelay: `${(i % 6) * 0.6}s`,
            }}
          />
        ))}
      </div>

      {/* Living Luxury City Skyline + Boulevard Traffic + Infinity Water Courtyard */}
      <svg
        viewBox="0 0 1440 400"
        preserveAspectRatio="xMidYMax slice"
        style={{
          position: 'absolute',
          bottom: 0,
          left: 0,
          width: '100%',
          height: '32%',
          minHeight: 175,
          maxHeight: 270,
        }}
      >
        <defs>
          <linearGradient id="bmTowerBack" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={phase.towerBackTop} stopOpacity="0.88" />
            <stop offset="100%" stopColor={phase.towerBackBottom} stopOpacity="0.98" />
          </linearGradient>
          <linearGradient id="bmTowerFront" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={phase.towerFrontTop} stopOpacity="0.96" />
            <stop offset="100%" stopColor={phase.towerFrontBottom} stopOpacity="1" />
          </linearGradient>
          <linearGradient id="bmWater" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor={phase.waterTop} stopOpacity="0.94" />
            <stop offset="100%" stopColor={phase.waterBottom} stopOpacity="1" />
          </linearGradient>
          <linearGradient id="bmGoldRim" x1="0%" y1="0%" x2="0%" y2="100%">
            <stop offset="0%" stopColor="#F3E5AB" stopOpacity="0.65" />
            <stop offset="100%" stopColor="#D4AF37" stopOpacity="0.12" />
          </linearGradient>
          <radialGradient id="bmLampHalo" cx="50%" cy="50%" r="50%">
            <stop offset="0%" stopColor="#F3E5AB" stopOpacity="0.9" />
            <stop offset="45%" stopColor="#D4AF37" stopOpacity="0.32" />
            <stop offset="100%" stopColor="#D4AF37" stopOpacity="0" />
          </radialGradient>
          <linearGradient id="bmHeadlightR" x1="0%" y1="50%" x2="100%" y2="50%">
            <stop offset="0%" stopColor="#F3E5AB" stopOpacity="0.72" />
            <stop offset="100%" stopColor="#F3E5AB" stopOpacity="0" />
          </linearGradient>
          <linearGradient id="bmHeadlightL" x1="100%" y1="50%" x2="0%" y2="50%">
            <stop offset="0%" stopColor="#93C5FD" stopOpacity="0.68" />
            <stop offset="100%" stopColor="#93C5FD" stopOpacity="0" />
          </linearGradient>
        </defs>

        {/* Distant luxury skyline */}
        <path
          d="M0 305V225H80V184H145V224H215V158H290V212H360V176H430V238H520V190H610V232H700V160H780V218H860V125H945V206H1020V145H1105V196H1180V108H1275V192H1355V152H1440V305Z"
          fill="url(#bmTowerBack)"
        />

        {/* Foreground Penthouse Towers */}
        <rect x="35" y="200" width="84" height="105" rx="3" fill="url(#bmTowerFront)" opacity="0.65" />
        <rect x="820" y="108" width="98" height="197" rx="3" fill="url(#bmTowerFront)" />
        <rect x="935" y="145" width="76" height="160" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1032" y="72" width="118" height="233" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1168" y="122" width="94" height="183" rx="3" fill="url(#bmTowerFront)" />
        <rect x="1280" y="165" width="84" height="140" rx="3" fill="url(#bmTowerFront)" />

        {/* Brushed Champagne Gold architectural crown & mullions */}
        <line x1="1032" y1="72" x2="1150" y2="72" stroke="#E5C158" strokeWidth="1.8" />
        <line x1="1033" y1="72" x2="1033" y2="305" stroke="url(#bmGoldRim)" strokeWidth="1.4" />
        <line x1="820" y1="108" x2="918" y2="108" stroke="#D4AF37" strokeWidth="1.4" />
        <line x1="821" y1="108" x2="821" y2="305" stroke="url(#bmGoldRim)" strokeWidth="1.2" />
        <line x1="1168" y1="122" x2="1262" y2="122" stroke="#D4AF37" strokeWidth="1.3" />

        {/* Apartment windows glowing dynamically as dusk/night arrives */}
        <g style={{ opacity: phase.windowOpacity, transition: 'opacity 2.6s ease-in-out' }}>
          {WINDOWS.map(([x, y, dur], idx) => (
            <rect
              key={idx}
              className={idx % 2 === 0 ? 'bm-window-live' : undefined}
              x={x}
              y={y}
              width="14"
              height="6"
              rx="1.5"
              fill={idx % 3 === 0 ? '#F3E5AB' : '#D4AF37'}
              fillOpacity={idx % 2 === 0 ? '0.82' : '0.52'}
              style={idx % 2 === 0 ? { animationDuration: `${dur}s`, animationDelay: `${(idx % 5) * 0.7}s` } : undefined}
            />
          ))}
        </g>

        {/* Luxury Boulevard Roadway */}
        <rect x="0" y="305" width="1440" height="38" fill="#071324" />
        <line x1="0" y1="305" x2="1440" y2="305" stroke="#D4AF37" strokeOpacity="0.32" strokeWidth="1" />
        <line x1="0" y1="324" x2="1440" y2="324" stroke="#F3E5AB" strokeOpacity="0.2" strokeWidth="1" strokeDasharray="18 16" />

        {/* Pulsing Streetlights along the boulevard */}
        {STREET_LAMPS.map((x, idx) => (
          <g key={x}>
            <line x1={x} y1="286" x2={x} y2="306" stroke="#8FA8C8" strokeOpacity="0.45" strokeWidth="1.4" />
            <circle
              className="bm-lamp-glow"
              cx={x}
              cy="285"
              r="14"
              fill="url(#bmLampHalo)"
              style={{
                opacity: phase.lampOpacity,
                transition: 'opacity 2.6s ease-in-out',
                animationDelay: `${(idx % 4) * 0.65}s`,
              }}
            />
            <circle cx={x} cy="285" r="2.2" fill="#F3E5AB" opacity={0.4 + phase.lampOpacity * 0.6} />
          </g>
        ))}

        {/* Eastbound Luxury Traffic (left -> right) */}
        {EASTBOUND_CARS.map((car, idx) => (
          <g
            key={`east-${idx}`}
            className="bm-car-right"
            style={{ animationDuration: car.duration, animationDelay: car.delay }}
          >
            <polygon
              points="34,316 86,311 86,322 34,319"
              fill="url(#bmHeadlightR)"
              style={{ opacity: phase.headlightOpacity, transition: 'opacity 2.6s ease-in-out' }}
            />
            <rect x="4" y="313" width="30" height="6" rx="2.5" fill={car.body} fillOpacity="0.9" />
            <rect x="11" y="309.5" width="14" height="4" rx="1.8" fill={car.body} fillOpacity="0.76" />
            <circle cx="4" cy="316" r="1.8" fill="#EF4444" />
            <circle cx="34" cy="316" r="1.8" fill="#F3E5AB" />
          </g>
        ))}

        {/* Westbound Luxury Traffic (right -> left) */}
        {WESTBOUND_CARS.map((car, idx) => (
          <g
            key={`west-${idx}`}
            className="bm-car-left"
            style={{ animationDuration: car.duration, animationDelay: car.delay }}
          >
            <polygon
              points="4,332 -48,327 -48,338 4,335"
              fill="url(#bmHeadlightL)"
              style={{ opacity: phase.headlightOpacity, transition: 'opacity 2.6s ease-in-out' }}
            />
            <rect x="4" y="329" width="30" height="6" rx="2.5" fill={car.body} fillOpacity="0.86" />
            <rect x="12" y="325.5" width="14" height="4" rx="1.8" fill={car.body} fillOpacity="0.72" />
            <circle cx="34" cy="332" r="1.8" fill="#EF4444" />
            <circle cx="4" cy="332" r="1.8" fill="#93C5FD" />
          </g>
        ))}

        {/* Calm Reflective Infinity Water Courtyard */}
        <rect x="0" y="343" width="1440" height="57" fill="url(#bmWater)" />
        <line x1="0" y1="343" x2="1440" y2="343" stroke="#D4AF37" strokeOpacity="0.35" strokeWidth="1" />

        {/* Shimmering water reflections */}
        {[
          [240, 356, 56, 0], [540, 364, 48, 1.1], [845, 355, 68, 0.5],
          [1048, 354, 92, 1.4], [1064, 368, 64, 0.8], [1190, 358, 58, 1.8], [1302, 362, 46, 0.3],
        ].map(([x, y, w, delay], idx) => (
          <rect
            key={idx}
            className="bm-water-ripple"
            x={x}
            y={y}
            width={w}
            height="2.5"
            rx="1.5"
            fill={idx % 2 === 0 ? '#F3E5AB' : '#93C5FD'}
            style={{ animationDelay: `${delay}s` }}
          />
        ))}
      </svg>
    </div>
  );
}

export default BlueMoonBackdrop;
