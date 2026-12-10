import { Button, Segmented } from 'antd';
import { UndoOutlined } from '@ant-design/icons';
import { formatDateTime } from '../utils/format';

/** Chuyển giữa dữ liệu đang dùng và dữ liệu đã xóa (xóa mềm, khôi phục được). */
export function DeletedSwitch({ value, onChange }) {
  return (
    <Segmented
      value={value ? 'deleted' : 'live'}
      onChange={(next) => onChange(next === 'deleted')}
      options={[
        { value: 'live', label: 'Đang dùng' },
        { value: 'deleted', label: 'Đã xóa' },
      ]}
    />
  );
}

export const DELETED_COLUMNS = [
  { title: 'Xóa lúc', dataIndex: 'deletedAt', render: formatDateTime },
  { title: 'Người xóa', dataIndex: 'deletedByName', render: (name) => name || '-' },
];

export function RestoreButton({ onClick }) {
  return (
    <Button size="small" icon={<UndoOutlined />} onClick={onClick}>
      Khôi phục
    </Button>
  );
}
