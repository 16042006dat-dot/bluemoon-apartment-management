import { useCallback, useEffect, useState } from 'react';
import { App, Button, Card, Col, Empty, Flex, Row, Select, Statistic, Table, Typography } from 'antd';
import { FileExcelOutlined, ReloadOutlined } from '@ant-design/icons';
import Chart from 'react-apexcharts';
import axiosClient from '../api/axiosClient';
import { formatMoney } from '../utils/format';
import { BILL_STATUS, renderTag } from '../utils/constants';

/** Cặp màu đã kiểm tra dễ phân biệt với người mù màu: xanh = đã thu, cam = còn thiếu. */
const COLORS = ['#257de0', '#f47230'];
const MAX_PERIODS = 8;

const shortMoney = (value) => {
  const number = Number(value || 0);
  if (number >= 1e9) return `${(number / 1e9).toLocaleString('vi-VN', { maximumFractionDigits: 1 })} tỷ`;
  if (number >= 1e6) return `${(number / 1e6).toLocaleString('vi-VN', { maximumFractionDigits: 1 })} tr`;
  return number.toLocaleString('vi-VN');
};

/** [ADMIN, KẾ TOÁN] Thống kê đóng góp: tổng thu theo đợt, tỷ lệ đóng, hộ chưa nộp, xuất Excel. */
function Statistics() {
  const { message } = App.useApp();

  const [stats, setStats] = useState(null);
  const [periods, setPeriods] = useState([]);
  const [periodId, setPeriodId] = useState(undefined);
  const [loading, setLoading] = useState(false);
  const [exporting, setExporting] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    try {
      setStats(await axiosClient.get('/admin/statistics/contributions', { params: { feePeriodId: periodId } }));
    } catch (err) {
      message.error(err.message);
    } finally {
      setLoading(false);
    }
  }, [periodId, message]);

  useEffect(() => {
    load();
  }, [load]);

  useEffect(() => {
    axiosClient
      .get('/admin/fee-periods')
      .then(setPeriods)
      .catch((err) => message.error(err.message));
  }, [message]);

  /** Tải file Excel báo cáo thu phí (theo đợt đang chọn hoặc tất cả). */
  const handleExport = async () => {
    setExporting(true);
    try {
      const blob = await axiosClient.get('/admin/statistics/export', {
        params: { feePeriodId: periodId },
        responseType: 'blob',
      });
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

  // Backend trả đợt mới nhất trước; biểu đồ vẽ từ cũ đến mới
  const chartPeriods = (stats?.periods || []).slice(0, MAX_PERIODS).reverse();

  const donutOptions = {
    labels: ['Đã đóng đủ', 'Chưa đóng đủ'],
    colors: COLORS,
    legend: { position: 'bottom' },
    stroke: { width: 2, colors: ['#fff'] },
    dataLabels: { enabled: false },
    tooltip: { y: { formatter: (value) => `${value} hóa đơn` } },
    plotOptions: {
      pie: {
        donut: {
          size: '70%',
          labels: {
            show: true,
            total: { show: true, showAlways: true, label: 'Tỷ lệ đóng', formatter: () => `${stats?.completionRate ?? 0}%` },
          },
        },
      },
    },
  };

  const columnOptions = {
    chart: { stacked: true, toolbar: { show: false } },
    colors: COLORS,
    xaxis: { categories: chartPeriods.map((p) => [p.feeTypeName, p.name]) },
    yaxis: { labels: { formatter: shortMoney } },
    tooltip: { shared: true, intersect: false, y: { formatter: formatMoney } },
    plotOptions: { bar: { columnWidth: '40%', borderRadius: 4, borderRadiusApplication: 'end' } },
    stroke: { width: 2, colors: ['#fff'] },
    dataLabels: { enabled: false },
    legend: { position: 'bottom' },
    grid: { borderColor: '#f0f0f0' },
  };
  const columnSeries = [
    { name: 'Đã thu', data: chartPeriods.map((p) => Number(p.totalCollected)) },
    // Khoản tự nguyện không có số phải thu nên phần còn thiếu là 0
    { name: 'Còn thiếu', data: chartPeriods.map((p) => Math.max(0, Number(p.totalDue) - Number(p.totalCollected))) },
  ];

  const empty = !stats?.totalBills;

  return (
    <Flex vertical gap="middle">
      <Card>
        <Flex justify="space-between" align="center" wrap gap="middle">
          <Typography.Title level={4} style={{ margin: 0 }}>
            Thống kê đóng góp
          </Typography.Title>
          <Flex gap="small" wrap>
            <Select
              allowClear
              showSearch
              optionFilterProp="label"
              placeholder="Tất cả đợt thu"
              options={periods.map((p) => ({ value: p.id, label: `${p.feeTypeName} - ${p.name}` }))}
              value={periodId}
              onChange={setPeriodId}
              style={{ width: 280 }}
            />
            <Button icon={<ReloadOutlined />} onClick={load}>
              Tải lại
            </Button>
            <Button type="primary" icon={<FileExcelOutlined />} loading={exporting} onClick={handleExport}>
              Xuất Excel
            </Button>
          </Flex>
        </Flex>
      </Card>

      <Row gutter={[16, 16]}>
        {[
          { title: 'Tổng phải thu', value: formatMoney(stats?.totalDue) },
          { title: 'Đã thu (gồm khoản tự nguyện)', value: formatMoney(stats?.totalCollected) },
          { title: 'Còn thiếu', value: formatMoney(stats?.totalOutstanding) },
          { title: 'Số hộ chưa đóng đủ', value: stats?.unpaidApartments ?? 0, suffix: `/ ${stats?.totalApartments ?? 0}` },
        ].map((item) => (
          <Col key={item.title} xs={24} sm={12} xl={6}>
            <Card>
              <Statistic {...item} />
            </Card>
          </Col>
        ))}
      </Row>

      <Row gutter={[16, 16]}>
        <Col xs={24} lg={9}>
          <Card title="Hóa đơn bắt buộc và gửi xe" style={{ height: '100%' }}>
            {empty ? (
              <Empty description="Không có hóa đơn bắt buộc" />
            ) : (
              <Chart type="donut" height={320} options={donutOptions} series={[stats.paidBills, stats.unpaidBills]} />
            )}
          </Card>
        </Col>
        <Col xs={24} lg={15}>
          <Card
            title={stats?.periods.length > MAX_PERIODS ? `Số tiền theo đợt thu (${MAX_PERIODS} đợt gần nhất)` : 'Số tiền theo đợt thu'}
            style={{ height: '100%' }}
          >
            {chartPeriods.length === 0 ? (
              <Empty description="Chưa có hóa đơn" />
            ) : (
              <Chart type="bar" height={320} options={columnOptions} series={columnSeries} />
            )}
          </Card>
        </Col>
      </Row>

      <Card title="Tổng thu theo đợt">
        <Table
          rowKey="feePeriodId"
          size="small"
          loading={loading}
          dataSource={stats?.periods || []}
          scroll={{ x: 700 }}
          columns={[
            { title: 'Loại phí', dataIndex: 'feeTypeName' },
            { title: 'Đợt thu', dataIndex: 'name' },
            { title: 'Đã đóng', key: 'paid', align: 'right', render: (_, p) => `${p.paidCount}/${p.billCount}` },
            { title: 'Tỷ lệ', dataIndex: 'completionRate', align: 'right', render: (value) => (value === null ? 'Tự nguyện' : `${value}%`) },
            { title: 'Phải thu', dataIndex: 'totalDue', align: 'right', render: formatMoney },
            { title: 'Đã thu', dataIndex: 'totalCollected', align: 'right', render: formatMoney },
          ]}
        />
      </Card>

      <Card title={`Hộ chưa đóng đủ (${stats?.unpaid.length ?? 0} hóa đơn)`}>
        <Table
          rowKey="billId"
          size="small"
          loading={loading}
          dataSource={stats?.unpaid || []}
          scroll={{ x: 850 }}
          columns={[
            { title: 'Căn hộ', dataIndex: 'apartmentCode', sorter: (a, b) => a.apartmentCode.localeCompare(b.apartmentCode) },
            { title: 'Chủ hộ', dataIndex: 'ownerName', render: (value) => value || '-' },
            { title: 'Số điện thoại', dataIndex: 'phoneNumber', render: (value) => value || '-' },
            { title: 'Loại phí', dataIndex: 'feeTypeName' },
            { title: 'Đợt thu', dataIndex: 'feePeriodName' },
            {
              title: 'Còn thiếu',
              dataIndex: 'remaining',
              align: 'right',
              render: formatMoney,
              sorter: (a, b) => a.remaining - b.remaining,
            },
            { title: 'Trạng thái', dataIndex: 'status', render: renderTag(BILL_STATUS) },
          ]}
        />
      </Card>
    </Flex>
  );
}

export default Statistics;
