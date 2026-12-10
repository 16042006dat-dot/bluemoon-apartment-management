import { useEffect, useState } from 'react';

const SCENES = [
  {
    name: 'Ánh trăng Hoàng kim',
    sky: 'radial-gradient(circle at 76% 22%, #15345E 0%, #0B1E38 44%, #061121 80%, #030A14 100%)',
    aura: 'radial-gradient(circle, rgba(212, 175, 55, 0.2) 0%, rgba(147, 197, 253, 0.12) 42%, transparent 72%)',
  },
  {
    name: 'Đêm Ngân hà',
    sky: 'radial-gradient(circle at 72% 18%, #1C3F73 0%, #0D2547 46%, #051226 82%, #020814 100%)',
    aura: 'radial-gradient(circle, rgba(87, 214, 255, 0.2) 0%, rgba(212, 175, 55, 0.1) 44%, transparent 72%)',
  },
  {
    name: 'Chạng vạng Champagne',
    sky: 'radial-gradient(circle at 74% 30%, #2B3354 0%, #142442 45%, #071426 80%, #030A14 100%)',
    aura: 'radial-gradient(circle, rgba(243, 229, 171, 0.22) 0%, rgba(212, 175, 55, 0.12) 45%, transparent 72%)',
  },
];

const SKY_STARS = [
  [6, 11, 2], [14, 22, 1.5], [23, 8, 2.2], [33, 18, 1.4], [44, 9, 1.8],
  [54, 15, 2], [65, 7, 1.6], [76, 12, 2.5], [87, 18, 1.7], [93, 9, 2],
  [11, 37, 1.4], [28, 32, 1.8], [48, 26, 1.5], [69, 30, 2], [85, 36, 1.6],
  [39, 41, 1.5], [61, 39, 1.8], [79, 44, 1.4],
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
 * Thành phố đêm BlueMoon sống động (60fps GPU-accelerated):
 * - 3 khung cảnh bầu trời chuyển tiếp mượt mà (tự động đổi mỗi 9s + chấm chọn góc phải)
 * - Mây ánh trăng trôi chậm, sao lấp lánh, sao băng lướt qua
 * - Cửa sổ căn hộ nhấp nháy dịu, đèn đường đại lộ phát sáng nhịp nhàng
 * - 2 làn xe hơi có đèn pha & đèn hậu chạy qua lại trước mặt hồ phản chiếu ánh trăng
 */
function BlueMoonBackdrop() {
  const [sceneIdx, setSceneIdx] = useState(0);

  useEffect(() => {
    const timer = setInterval(() => {
      setSceneIdx((prev) => (prev + 1) % SCENES.length);
    }, 9000);
    return () => clearInterval(timer);
  }, []);

  return (
    <>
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
        {/* Cross-fading multi-scene sky layers */}
        {SCENES.map((scene, idx) => (
          <div
            key={scene.name}
            style={{
              position: 'absolute',
              inset: 0,
              background: scene.sky,
              opacity: idx === sceneIdx ? 1 : 0,
              transition: 'opacity 2.2s ease-in-out',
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
            background: SCENES[sceneIdx].aura,
            transition: 'background 2.2s ease-in-out',
          }}
        />

        {/* Drifting moonlight clouds */}
        <div
          className="bm-cloud-drift"
          style={{
            position: 'absolute',
            top: '14%',
            left: '-10%',
            width: '120%',
            height: 150,
            background:
              'radial-gradient(ellipse 36% 45% at 28% 50%, rgba(220, 232, 245, 0.08), transparent 70%), radial-gradient(ellipse 34% 48% at 74% 45%, rgba(243, 229, 171, 0.09), transparent 72%)',
          }}
        />

        {/* Subtle golden celestial arcs */}
        <svg
          viewBox="0 0 1440 800"
          preserveAspectRatio="xMidYMid slice"
          style={{ position: 'absolute', inset: 0, width: '100%', height: '100%', opacity: 0.32 }}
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

        {/* Occasional shooting star */}
        <span className="bm-shooting-star" style={{ top: '16%', right: '14%' }} />

        {/* Twinkling golden starfield */}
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

        {/* Living Luxury City Skyline + Boulevard Traffic + Infinity Water Courtyard */}
        <svg
          viewBox="0 0 1440 400"
          preserveAspectRatio="xMidYMax slice"
          style={{
            position: 'absolute',
            bottom: 0,
            left: 0,
            width: '100%',
            height: '30%',
            minHeight: 165,
            maxHeight: 255,
          }}
        >
          <defs>
            <linearGradient id="bmTowerBack" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#102746" stopOpacity="0.82" />
              <stop offset="100%" stopColor="#050F1E" stopOpacity="0.98" />
            </linearGradient>
            <linearGradient id="bmTowerFront" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#15325A" stopOpacity="0.94" />
              <stop offset="100%" stopColor="#040C18" stopOpacity="1" />
            </linearGradient>
            <linearGradient id="bmWater" x1="0%" y1="0%" x2="0%" y2="100%">
              <stop offset="0%" stopColor="#0B1E38" stopOpacity="0.94" />
              <stop offset="100%" stopColor="#030912" stopOpacity="1" />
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
          <rect x="35" y="200" width="84" height="105" rx="3" fill="url(#bmTowerFront)" opacity="0.6" />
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

          {/* Gently breathing / flickering apartment windows */}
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
              fillOpacity={idx % 2 === 0 ? '0.68' : '0.38'}
              style={idx % 2 === 0 ? { animationDuration: `${dur}s`, animationDelay: `${(idx % 5) * 0.7}s` } : undefined}
            />
          ))}

          {/* Luxury Night Boulevard Roadway */}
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
                style={{ animationDelay: `${(idx % 4) * 0.65}s` }}
              />
              <circle cx={x} cy="285" r="2.2" fill="#F3E5AB" />
            </g>
          ))}

          {/* Eastbound Luxury Traffic (left -> right) */}
          {EASTBOUND_CARS.map((car, idx) => (
            <g
              key={`east-${idx}`}
              className="bm-car-right"
              style={{ animationDuration: car.duration, animationDelay: car.delay }}
            >
              <polygon points="34,316 86,311 86,322 34,319" fill="url(#bmHeadlightR)" />
              <rect x="4" y="313" width="30" height="6" rx="2.5" fill={car.body} fillOpacity="0.88" />
              <rect x="11" y="309.5" width="14" height="4" rx="1.8" fill={car.body} fillOpacity="0.72" />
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
              <polygon points="4,332 -48,327 -48,338 4,335" fill="url(#bmHeadlightL)" />
              <rect x="4" y="329" width="30" height="6" rx="2.5" fill={car.body} fillOpacity="0.82" />
              <rect x="12" y="325.5" width="14" height="4" rx="1.8" fill={car.body} fillOpacity="0.68" />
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

      {/* Interactive Scene Switcher Pill (bottom-right) */}
      <div className="bm-scene-switcher" aria-label="Chọn khung cảnh nền">
        <span style={{ color: '#F3E5AB', fontSize: 11.5, fontWeight: 500, marginRight: 4 }}>
          {SCENES[sceneIdx].name}
        </span>
        {SCENES.map((scene, idx) => (
          <button
            key={scene.name}
            type="button"
            className={`bm-scene-dot${idx === sceneIdx ? ' active' : ''}`}
            title={scene.name}
            aria-label={scene.name}
            onClick={() => setSceneIdx(idx)}
          />
        ))}
      </div>
    </>
  );
}

export default BlueMoonBackdrop;
