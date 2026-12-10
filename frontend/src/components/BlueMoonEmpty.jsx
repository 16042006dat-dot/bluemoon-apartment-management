import { Flex, Typography } from 'antd';

/**
 * Empty state đồng bộ thương hiệu BlueMoon (mặt trăng nhỏ + ngôi sao).
 */
function BlueMoonEmpty({
  title = 'Chưa có dữ liệu nào',
  description = 'Hãy thêm thông tin đầu tiên để bắt đầu quản lý.',
  action = null,
}) {
  return (
    <Flex vertical align="center" justify="center" gap={8} style={{ padding: '28px 16px' }}>
      <svg width="72" height="72" viewBox="0 0 80 80" fill="none" aria-hidden="true">
        <circle cx="40" cy="40" r="34" fill="#F0F6FF" />
        <ellipse
          cx="40"
          cy="43"
          rx="27"
          ry="10"
          stroke="#57D6FF"
          strokeOpacity="0.55"
          strokeWidth="1.5"
          transform="rotate(-18 40 43)"
        />
        <path
          d="M47 22A17 17 0 1 0 56 50A13.5 13.5 0 1 1 47 22Z"
          fill="#1677FF"
          fillOpacity="0.85"
        />
        <circle cx="59" cy="27" r="2.6" fill="#57D6FF" />
        <circle cx="22" cy="26" r="1.8" fill="#1677FF" fillOpacity="0.45" />
        <circle cx="26" cy="56" r="1.4" fill="#57D6FF" />
      </svg>
      <Typography.Text strong style={{ color: '#172B4D', fontSize: 14.5 }}>
        {title}
      </Typography.Text>
      <Typography.Text style={{ color: '#8190A5', fontSize: 13 }}>
        {description}
      </Typography.Text>
      {action && <div style={{ marginTop: 6 }}>{action}</div>}
    </Flex>
  );
}

export default BlueMoonEmpty;
