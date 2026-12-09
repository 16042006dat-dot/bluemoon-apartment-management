import { useCallback, useEffect, useState } from 'react';
import { App, Button, Card, Col, Flex, Progress, Row, Select, Statistic, Typography } from 'antd';
import { FileExcelOutlined, ReloadOutlined } from '@ant-design/icons';
import axiosClient from '../api/axiosClient';
import { formatMoney } from '../utils/format';

const percent = (part, total) => (Number(total) > 0 ? Math.round((Number(part) / Number(total)) * 100) : 0);

function Statistics() {
  const { message } = App.useApp();

  const [summary, setSummary] = useState(null);
  const [periods, setPeriods] = useState([]);
  const [periodId, setPeriodId] = useState(null);
  const [loading, setLoading] = useState(false);
  const [exporting, setExporting] = useState(false);

  const loadSummary = useCallback(async () => {
    setLoading(true);
    try {
      const params = periodId ? { periodId } : {};
      setSummary(await axiosClient.get('/admin/statistics/summary', { params }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [periodId, message]);

  /** Tải file Excel báo cáo thu phí (theo đợt đang chọn hoặc tất cả). */
  const handleExport = async () => {
    setExporting(true);
    try {
      const params = periodId ? { periodId } : {};
      const blob = await axiosClient.get('/admin/statistics/export', { params, responseType: 'blob' });
      const url = URL.createObjectURL(blob);
      const link = document.createElement('a');
      link.href = url;
      link.download = periodId ? `bao-cao-thu-phi-dot-${periodId}.xlsx` : 'bao-cao-thu-phi-tat-ca.xlsx';
      document.body.appendChild(link);
      link.click();
      link.remove();
      URL.revokeObjectURL(url);
    } catch (err) {
      message.error(err.message);
    } finally {
      setExporting(false);
    }
  };

  useEffect(() => {
    axiosClient
      .get('/admin/fee-periods')
      .then(setPeriods)
      .catch((err) => message.error(err.message));
  }, [message]);

  useEffect(() => {
    loadSummary();
  }, [loadSummary]);

  const s = summary || {};
  const paidRatio = percent(s.paidCount, s.totalPayments);
  const amountRatio = percent(s.totalAmountCollected, s.totalAmountDue);

  return (
    <Flex vertical gap="middle">
      <Card>
        <Flex justify="space-between" align="center" wrap gap="middle">
          <Typography.Title level={4} style={{ margin: 0 }}>
            Thống kê thu phí
          </Typography.Title>
          <Flex gap="small">
            <Select
              allowClear
              placeholder="Tất cả đợt thu"
              options={periods.map((p) => ({ value: p.id, label: p.name }))}
              value={periodId}
              onChange={setPeriodId}
              style={{ width: 220 }}
            />
            <Button icon={<ReloadOutlined />} onClick={loadSummary}>
              Tải lại
            </Button>
            <Button type="primary" icon={<FileExcelOutlined />} loading={exporting} onClick={handleExport}>
              Xuất Excel
            </Button>
          </Flex>
        </Flex>
      </Card>

      <Row gutter={[16, 16]}>
        <Col xs={24} sm={12} lg={6}>
          <Card loading={loading}>
            <Statistic title="Tổng số căn hộ" value={s.totalApartments ?? 0} />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card loading={loading}>
            <Statistic title="Số hộ chưa đóng" value={s.unpaidApartments ?? 0} />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card loading={loading}>
            <Statistic title="Phiếu đã đóng" value={s.paidCount ?? 0} suffix={`/ ${s.totalPayments ?? 0}`} />
          </Card>
        </Col>
        <Col xs={24} sm={12} lg={6}>
          <Card loading={loading}>
            <Statistic title="Phiếu chưa đóng" value={s.unpaidCount ?? 0} suffix={`/ ${s.totalPayments ?? 0}`} />
          </Card>
        </Col>
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} md={10}>
          <Card title="Tỷ lệ phiếu đã đóng" loading={loading}>
            <Flex justify="center">
              <Progress type="circle" percent={paidRatio} size={180} />
            </Flex>
            <Flex justify="space-around" style={{ marginTop: 16 }}>
              <Typography.Text>Đã đóng: {s.paidCount ?? 0}</Typography.Text>
              <Typography.Text type="danger">Chưa đóng: {s.unpaidCount ?? 0}</Typography.Text>
            </Flex>
          </Card>
        </Col>
        <Col xs={24} md={14}>
          <Card title="Số tiền" loading={loading}>
            <Flex vertical gap="large">
              <div>
                <Typography.Text>Tổng phải thu: {formatMoney(s.totalAmountDue)}</Typography.Text>
                <Progress percent={100} showInfo={false} />
              </div>
              <div>
                <Typography.Text>Đã thu: {formatMoney(s.totalAmountCollected)}</Typography.Text>
                <Progress percent={amountRatio} status="success" />
              </div>
              <div>
                <Typography.Text type="danger">Còn nợ: {formatMoney(s.totalAmountOutstanding)}</Typography.Text>
                <Progress percent={percent(s.totalAmountOutstanding, s.totalAmountDue)} status="exception" />
              </div>
            </Flex>
          </Card>
        </Col>
      </Row>
    </Flex>
  );
}

export default Statistics;
