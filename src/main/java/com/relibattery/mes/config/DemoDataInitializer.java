package com.relibattery.mes.config;

import com.relibattery.mes.common.PasswordUtil;
import com.relibattery.mes.entity.*;
import com.relibattery.mes.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

/**
 * 初始化演示数据，数据口径全部取自《可行性研究报告》：
 * 表 3-4 产品方案、1.1.4 产线规模、附表 4 设备清单、表 3-2 客户验证、6.4 绩效指标。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private final SysUserRepository userRepository;
    private final ProductRepository productRepository;
    private final ProductionLineRepository lineRepository;
    private final EquipmentRepository equipmentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final QualityInspectionRepository qualityRepository;
    private final MaterialRepository materialRepository;
    private final StockMovementRepository movementRepository;
    private final CellRepository cellRepository;
    private final CellProcessRepository cellProcessRepository;

    private static final String[][] PROCESS_DEF = {
            {"搅拌", "双行星搅拌机", "固含量 68%，真空度 -95 kPa"},
            {"涂布", "挤压式涂布机", "面密度 12.5 mg/cm²，车速 30 m/min"},
            {"辊压", "双辊辊压机", "压实密度 3.2 g/cm³，压力 80 t"},
            {"分切", "激光分切机", "分切宽度公差 ±0.1 mm"},
            {"叠片", "高速叠片机", "叠片节拍 0.6 s/片"},
            {"封装", "热压封装机", "封头温度 130 ℃，压力 0.6 MPa"},
            {"注液", "注液机", "半固态电解质 0.35 g"},
            {"化成", "化成柜", "0.05C 恒流化成，512 通道"},
            {"分容", "分容柜", "分容容量分档 ±1.5%"},
            {"检测", "X-Ray 检测机", "在线全检，弯折 R3 mm / 10 万次"}
    };

    /** 设备清单：名称 / 型号能力 / 类别 / 数量 / 单价（万元） */
    private static final Object[][] EQUIPMENT_DEF = {
            {"双行星搅拌机", "60 L 真空", "前段", 4, 80},
            {"挤压式涂布机", "400 mm / 30 m·min⁻¹", "前段", 2, 320},
            {"双辊辊压机", "80 t", "前段", 2, 140},
            {"激光分切机", "±0.1 mm", "前段", 2, 130},
            {"极片烘箱", "四段温控", "前段", 8, 15},
            {"高速叠片机", "0.6 s/片", "中段", 6, 180},
            {"超声波焊接机", "25 N", "中段", 8, 40},
            {"热压封装机", "130 ℃ / 0.6 MPa", "中段", 4, 120},
            {"X-Ray 检测机", "在线全检", "后段", 4, 115},
            {"注液机", "半固态", "后段", 2, 130},
            {"化成柜", "512 通道", "后段", 12, 40},
            {"分容柜", "512 通道", "后段", 14, 30},
            {"高温老化房", "45 ℃", "后段", 4, 60},
            {"自动包装线", "在线贴标", "后段", 2, 30},
            {"电化学工作站", "多通道", "检测", 4, 45},
            {"弯折试验机", "R3 mm", "检测", 4, 40},
            {"气密性检测仪", "1×10⁻⁶ Pa·m³/s", "检测", 2, 60},
            {"制氮及除湿系统", "200 Nm³/h", "公用", 2, 210}
    };

    private final Random random = new Random(20260101L);

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("检测到已有数据，跳过演示数据初始化");
            return;
        }
        log.info("开始初始化演示数据…");
        initUsers();
        List<Product> products = initProducts();
        List<ProductionLine> lines = initLines();
        initEquipments(lines);
        initMaterials();
        List<WorkOrder> orders = initWorkOrders(products, lines);
        initQuality(orders);
        initCells(orders);
        log.info("演示数据初始化完成：产品 {} 个，产线 {} 条，设备 {} 台，工单 {} 个，电芯 {} 只",
                products.size(), lines.size(), equipmentRepository.count(),
                orders.size(), cellRepository.count());
    }

    private void initUsers() {
        userRepository.save(user("admin", "123456", "陈梓杰", "管理员", "信息管理部", "13800000001"));
        userRepository.save(user("prod", "123456", "李明", "生产", "生产制造部", "13800000002"));
        userRepository.save(user("qc", "123456", "王芳", "质量", "质量管理部", "13800000003"));
    }

    private SysUser user(String username, String pwd, String realName, String role, String dept, String phone) {
        SysUser u = new SysUser();
        u.setUsername(username);
        u.setPassword(PasswordUtil.hash(pwd));
        u.setRealName(realName);
        u.setRole(role);
        u.setDept(dept);
        u.setPhone(phone);
        u.setStatus(1);
        return u;
    }

    private List<Product> initProducts() {
        List<Product> list = new ArrayList<>();
        list.add(product("RL-W", "RL-W 系列", "RL-W", "30×20×2.0 mm", 180, 420, "智能手表、手环", "量产"));
        list.add(product("RL-WP", "RL-W Pro 系列", "RL-W Pro", "32×22×1.8 mm", 220, 450, "旗舰智能手表", "量产"));
        list.add(product("RL-E", "RL-E 系列", "RL-E", "25×12×1.2 mm", 55, 400, "TWS 耳机", "量产"));
        list.add(product("RL-G", "RL-G 系列", "RL-G", "45×18×1.5 mm", 120, 430, "AR/AI 眼镜镜腿", "量产"));
        list.add(product("RL-R", "RL-R 系列", "RL-R", "Φ18×3.0 mm", 45, 380, "智能戒指", "中试"));
        list.add(product("RL-M", "RL-M 系列", "RL-M", "35×25×1.0 mm", 60, 360, "医疗贴片", "中试"));
        return productRepository.saveAll(list);
    }

    private Product product(String code, String series, String modelName, String spec,
                            int capacity, int density, String app, String status) {
        Product p = new Product();
        p.setCode(code);
        p.setSeries(series);
        p.setModelName(modelName);
        p.setSpec(spec);
        p.setCapacityMah(capacity);
        p.setEnergyDensity(density);
        p.setApplication(app);
        p.setStatus(status);
        return p;
    }

    private List<ProductionLine> initLines() {
        List<ProductionLine> list = new ArrayList<>();
        list.add(line("L0", "中试线", "中试线", 200, "万级洁净，露点 ≤ -40 ℃"));
        list.add(line("L1", "量产一线", "量产线", 525, "万级洁净，露点 ≤ -40 ℃"));
        list.add(line("L2", "量产二线", "量产线", 525, "万级洁净，露点 ≤ -40 ℃"));
        return lineRepository.saveAll(list);
    }

    private ProductionLine line(String code, String name, String type, int capacity, String clean) {
        ProductionLine l = new ProductionLine();
        l.setCode(code);
        l.setName(name);
        l.setType(type);
        l.setAnnualCapacity(capacity);
        l.setCleanLevel(clean);
        l.setStatus("运行");
        return l;
    }

    private void initEquipments(List<ProductionLine> lines) {
        List<Equipment> list = new ArrayList<>();
        int typeIndex = 0;
        for (Object[] def : EQUIPMENT_DEF) {
            typeIndex++;
            String name = (String) def[0];
            String model = (String) def[1];
            String category = (String) def[2];
            int qty = (Integer) def[3];
            int price = (Integer) def[4];
            for (int i = 1; i <= qty; i++) {
                Equipment e = new Equipment();
                e.setCode("EQ-" + String.format("%02d", typeIndex) + "-" + String.format("%02d", i));
                e.setName(name);
                e.setModel(model);
                e.setCategory(category);
                if (!"检测".equals(category) && !"公用".equals(category)) {
                    ProductionLine line = lines.get(random.nextInt(lines.size()));
                    e.setLineId(line.getId());
                    e.setLineName(line.getName());
                }
                int r = random.nextInt(100);
                if (r < 80) {
                    e.setStatus("运行");
                } else if (r < 92) {
                    e.setStatus("待机");
                } else if (r < 97) {
                    e.setStatus("保养");
                } else {
                    e.setStatus("故障");
                }
                e.setRunHours(BigDecimal.valueOf(280 + random.nextInt(220))
                        .setScale(1, RoundingMode.HALF_UP));
                e.setDowntimeHours(BigDecimal.valueOf(8 + random.nextInt(40))
                        .setScale(1, RoundingMode.HALF_UP));
                int ideal = 1200 + random.nextInt(900);
                int actual = (int) (ideal * (0.74 + random.nextDouble() * 0.2));
                int good = (int) (actual * (0.972 + random.nextDouble() * 0.025));
                e.setIdealOutput(ideal);
                e.setActualOutput(actual);
                e.setGoodOutput(good);
                e.setUnitPrice(BigDecimal.valueOf(price));
                e.setInstallDate(LocalDate.now().minusDays(200L + random.nextInt(300)));
                e.setLastMaintainDate(LocalDate.now().minusDays(random.nextInt(40)));
                list.add(e);
            }
        }
        equipmentRepository.saveAll(list);
    }

    private void initMaterials() {
        List<Material> list = new ArrayList<>();
        list.add(material("M-CAT01", "复合正极材料 NCM811", "正极材料", "kg", 1280, 500, 42, 210, "当升科技"));
        list.add(material("M-LI01", "超薄金属锂负极 20 μm", "负极材料", "卷", 318, 150, 11, 1800, "赣锋锂业"));
        list.add(material("M-SE01", "复合固态电解质", "电解质", "kg", 260, 300, 9, 2600, "清陶能源"));
        list.add(material("M-AL01", "铝塑封装膜", "封装材料", "㎡", 4200, 2000, 150, 26, "新纶新材"));
        list.add(material("M-TAB01", "镍钴极耳", "封装材料", "万个", 62, 30, 2, 1200, "海亮股份"));
        list.add(material("M-NMP01", "NMP 溶剂", "辅材", "kg", 920, 400, 30, 22, "常州恒信"));
        list.add(material("M-CB01", "导电剂 Super-P", "辅材", "kg", 176, 200, 6, 85, "天奈科技"));
        list.add(material("M-EL01", "半固态电解液", "电解质", "kg", 152, 100, 5, 900, "天赐材料"));
        materialRepository.saveAll(list);

        List<StockMovement> moves = new ArrayList<>();
        String[] types = {"入库", "出库"};
        for (int i = 0; i < 12; i++) {
            Material m = list.get(random.nextInt(list.size()));
            StockMovement mv = new StockMovement();
            mv.setMaterialId(m.getId());
            mv.setMaterialCode(m.getCode());
            mv.setMaterialName(m.getName());
            mv.setType(types[random.nextInt(2)]);
            mv.setQty(BigDecimal.valueOf(5 + random.nextInt(60)));
            mv.setOperator(i % 2 == 0 ? "供应链部-张伟" : "供应链部-刘洋");
            mv.setRemark(i % 2 == 0 ? "供应商送货入库" : "生产领料出库");
            mv.setCreatedAt(LocalDateTime.now().minusDays(random.nextInt(10)).withHour(8 + random.nextInt(9)));
            moves.add(mv);
        }
        movementRepository.saveAll(moves);
    }

    private Material material(String code, String name, String category, String unit,
                              double stock, double safety, double daily, double price, String supplier) {
        Material m = new Material();
        m.setCode(code);
        m.setName(name);
        m.setCategory(category);
        m.setUnit(unit);
        m.setStockQty(BigDecimal.valueOf(stock));
        m.setSafetyStock(BigDecimal.valueOf(safety));
        m.setAvgDailyUsage(BigDecimal.valueOf(daily));
        m.setUnitPrice(BigDecimal.valueOf(price));
        m.setSupplier(supplier);
        return m;
    }

    private List<WorkOrder> initWorkOrders(List<Product> products, List<ProductionLine> lines) {
        List<WorkOrder> list = new ArrayList<>();
        String prefix = "WO" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        // 已完成工单
        list.add(order(prefix + "-001", products.get(1), lines.get(1), "常州头部手表品牌A",
                20000, 19960, 40, -26, -9, -9, "已完成", "高"));
        list.add(order(prefix + "-002", products.get(0), lines.get(0), "深圳手表品牌B",
                15000, 14910, 90, -20, -4, -4, "已完成", "中"));
        list.add(order(prefix + "-003", products.get(2), lines.get(2), "TWS 耳机品牌C",
                30000, 29680, 320, -18, -6, -4, "已完成", "高"));
        list.add(order(prefix + "-004", products.get(3), lines.get(1), "AR 眼镜厂商D",
                12000, 11935, 65, -12, -1, -1, "已完成", "中"));
        // 生产中
        list.add(order(prefix + "-005", products.get(1), lines.get(1), "常州头部手表品牌A",
                18000, 6200, 48, -6, 5, null, "生产中", "高"));
        list.add(order(prefix + "-006", products.get(2), lines.get(2), "TWS 耳机品牌C",
                26000, 9400, 120, -5, 7, null, "生产中", "中"));
        // 已派发
        list.add(order(prefix + "-007", products.get(3), lines.get(1), "AR 眼镜厂商D",
                9000, 0, 0, 1, 12, null, "已派发", "中"));
        list.add(order(prefix + "-008", products.get(4), lines.get(0), "智能戒指客户F",
                6000, 0, 0, 2, 15, null, "已派发", "低"));
        // 待派发
        list.add(order(prefix + "-009", products.get(0), lines.get(2), "深圳手表品牌B",
                22000, 0, 0, 5, 24, null, "待派发", "中"));
        list.add(order(prefix + "-010", products.get(5), lines.get(0), "医疗贴片企业E",
                4000, 0, 0, 8, 28, null, "待派发", "低"));
        return workOrderRepository.saveAll(list);
    }

    private WorkOrder order(String no, Product product, ProductionLine line, String customer,
                            int planQty, int actualQty, int defectQty,
                            int startOffset, int endOffset, Integer actualEndOffset,
                            String status, String priority) {
        WorkOrder o = new WorkOrder();
        o.setOrderNo(no);
        o.setProductId(product.getId());
        o.setProductCode(product.getCode());
        o.setProductName(product.getSeries() + " " + product.getSpec());
        o.setLineId(line.getId());
        o.setLineName(line.getName());
        o.setCustomer(customer);
        o.setPlanQty(planQty);
        o.setActualQty(actualQty);
        o.setDefectQty(defectQty);
        o.setPlanStart(LocalDate.now().plusDays(startOffset));
        o.setPlanEnd(LocalDate.now().plusDays(endOffset));
        if (actualEndOffset != null) {
            o.setActualEnd(LocalDate.now().plusDays(actualEndOffset).atTime(17, 30));
        }
        o.setStatus(status);
        o.setPriority(priority);
        o.setCreatedBy("prod");
        o.setCreatedAt(LocalDate.now().plusDays(startOffset - 1).atTime(9, 0));
        o.setUpdatedAt(LocalDateTime.now());
        return o;
    }

    private void initQuality(List<WorkOrder> orders) {
        List<QualityInspection> list = new ArrayList<>();
        String prefix = "QI" + LocalDate.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        int seq = 1;
        String[] inspectors = {"王芳", "赵磊", "孙倩"};
        String[][] processes = {
                {"IQC", "来料检验", "来料批次外观、尺寸、面密度抽检"},
                {"IPQC", "涂布工序", "面密度与极片厚度抽检"},
                {"IPQC", "叠片工序", "叠片对齐度与极片数量抽检"},
                {"FQC", "成品电性能", "容量、内阻、电压全检抽样复核"},
                {"FQC", "出货检验", "批次一致性与外观最终检验"}
        };
        List<WorkOrder> usable = orders.stream()
                .filter(o -> !"待派发".equals(o.getStatus())).toList();
        for (int day = 6; day >= 0; day--) {
            int records = 3 + random.nextInt(3);
            for (int i = 0; i < records; i++) {
                String[] def = processes[random.nextInt(processes.length)];
                WorkOrder order = usable.get(random.nextInt(usable.size()));
                int sample = 120 + random.nextInt(280);
                int fail = random.nextInt(100) < 12 ? 1 + random.nextInt(4) : 0;
                QualityInspection q = new QualityInspection();
                q.setInspectNo(prefix + "-" + String.format("%03d", seq++));
                q.setWorkOrderId(order.getId());
                q.setOrderNo(order.getOrderNo());
                q.setType(def[0]);
                q.setProcessName(def[1]);
                q.setSampleQty(sample);
                q.setPassQty(sample - fail);
                q.setFailQty(fail);
                q.setDefectDesc(fail > 0 ? "极片边缘毛刺、外观轻微划伤" : null);
                q.setInspector(inspectors[random.nextInt(inspectors.length)]);
                q.setResult(fail == 0 ? "合格" : "不合格");
                q.setInspectedAt(LocalDate.now().minusDays(day)
                        .atTime(9 + random.nextInt(9), random.nextInt(60)));
                q.setRemark(def[2]);
                list.add(q);
            }
        }
        qualityRepository.saveAll(list);
    }

    private void initCells(List<WorkOrder> orders) {
        Map<String, Integer> seqMap = new HashMap<>();
        List<Cell> cells = new ArrayList<>();
        List<CellProcess> processes = new ArrayList<>();
        List<WorkOrder> targets = orders.stream()
                .filter(o -> "已完成".equals(o.getStatus()) || "生产中".equals(o.getStatus()))
                .toList();
        for (int day = 6; day >= 0; day--) {
            for (WorkOrder order : targets) {
                if (random.nextDouble() > 0.55) {
                    continue;
                }
                Product product = productRepository.findById(order.getProductId()).orElse(null);
                int baseCapacity = product != null && product.getCapacityMah() != null ? product.getCapacityMah() : 180;
                String dateStr = LocalDate.now().minusDays(day).format(DateTimeFormatter.ofPattern("yyyyMMdd"));
                String prefix = order.getProductCode() + "-" + dateStr;
                int seq = seqMap.merge(prefix, 0, (a, b) -> a) + 1;
                int count = 18 + random.nextInt(24);
                for (int i = 0; i < count; i++) {
                    Cell cell = new Cell();
                    cell.setCellCode(prefix + "-" + String.format("%04d", seq + i));
                    cell.setWorkOrderId(order.getId());
                    cell.setOrderNo(order.getOrderNo());
                    cell.setProductCode(order.getProductCode());
                    cell.setCapacityMah(BigDecimal.valueOf(baseCapacity + random.nextInt(7) - 3)
                            .setScale(1, RoundingMode.HALF_UP));
                    cell.setVoltage(BigDecimal.valueOf(3.85 + random.nextDouble() * 0.12)
                            .setScale(3, RoundingMode.HALF_UP));
                    cell.setInternalResistance(BigDecimal.valueOf(18 + random.nextDouble() * 8)
                            .setScale(2, RoundingMode.HALF_UP));
                    boolean ok = random.nextDouble() > 0.02;
                    cell.setStatus(ok ? "合格" : "不合格");
                    cell.setCreatedAt(LocalDate.now().minusDays(day)
                            .atTime(8 + random.nextInt(10), random.nextInt(60)));
                    cells.add(cell);
                }
                seqMap.put(prefix, seq + count);
            }
        }
        cellRepository.saveAll(cells);

        Map<String, String> eqCodeCache = new HashMap<>();
        for (Cell cell : cells) {
            LocalDateTime start = cell.getCreatedAt().minusHours(9);
            for (int p = 0; p < PROCESS_DEF.length; p++) {
                String[] def = PROCESS_DEF[p];
                CellProcess cp = new CellProcess();
                cp.setCellId(cell.getId());
                cp.setCellCode(cell.getCellCode());
                cp.setSeqNo(p + 1);
                cp.setProcessName(def[0]);
                cp.setEquipmentCode(eqCodeCache.computeIfAbsent(def[1], this::findEquipmentCode));
                cp.setOperator(p % 2 == 0 ? "生产制造部-李明" : "生产制造部-周涛");
                cp.setParamValue(def[2]);
                cp.setResult("合格".equals(cell.getStatus()) ? "合格" : (p >= 8 ? "不合格" : "合格"));
                cp.setOccurredAt(start.plusMinutes((long) p * 52 + random.nextInt(8)));
                processes.add(cp);
            }
        }
        cellProcessRepository.saveAll(processes);
    }

    private String findEquipmentCode(String name) {
        return equipmentRepository.findByNameOrderByIdAsc(name).stream()
                .findFirst().map(Equipment::getCode).orElse("EQ-UNKNOWN");
    }
}
