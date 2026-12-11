import { Flex, Typography } from 'antd';

/**
 * Empty state chuẩn 5-Star Hospitality: Trăng khuyết vàng Champagne + tháp Penthouse + sao 4 cánh.
 */
function BlueMoonEmpty({
  title = 'Chưa có dữ liệu nào',
  description = 'Hãy thêm thông tin đầu tiên để bắt đầu quản lý.',
  action = null,
}) {
  return (
    <Flex vertical align="center" justify="center" gap={8} style={{ padding: '30px 16px' }}>
      <svg width="78" height="78" viewBox="0 0 84 84" fill="none" aria-hidden="true">
        <circle cx="42" cy="42" r="36" fill="#FDF8EE" stroke="rgba(212, 175, 55, 0.35)" strokeWidth="1" />
        <ellipse
          cx="42"
          cy="45"
          rx="28"
          ry="10"
          stroke="#D4AF37"
          strokeOpacity="0.5"
          strokeWidth="1.3"
          transform="rotate(-18 42 45)"
        />
        <path d="M46 21A16 16 0 1 0 54 48A12.5 12.5 0 1 1 46 21Z" fill="#0B1E38" />
        <path d="M45 58V39L51 37V58H45Z" fill="#0B1E38" stroke="#D4AF37" strokeWidth="1" />
        <path d="M53 58V44L58 45.5V58H53Z" fill="#14213D" stroke="#C5A059" strokeWidth="0.9" />
        <path d="M61 24L62 26.5L64.5 27.5L62 28.5L61 31L60 28.5L57.5 27.5L60 26.5L61 24Z" fill="#D4AF37" />
        <circle cx="24" cy="27" r="1.8" fill="#C5A059" />
        <circle cx="27" cy="58" r="1.5" fill="#D4AF37" fillOpacity="0.7" />
      </svg>
      <Typography.Text strong style={{ color: 'var(--bm-text-primary)', fontSize: 14.5 }}>
        {title}
      </Typography.Text>
      <Typography.Text style={{ color: 'var(--bm-text-secondary)', fontSize: 13 }}>
        {description}
      </Typography.Text>
      {action && <div style={{ marginTop: 6 }}>{action}</div>}
    </Flex>
  );
}

export default BlueMoonEmpty;
