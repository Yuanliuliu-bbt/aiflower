package com.example.aiflower;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class CareTipsActivity extends AppCompatActivity {

    private RecyclerView recyclerTips;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_care_tips);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());
        findViewById(R.id.btn_environment).setOnClickListener(v ->
                startActivity(new Intent(this, EnvironmentCheckActivity.class)));
        recyclerTips = findViewById(R.id.recycler_tips);
        recyclerTips.setLayoutManager(new LinearLayoutManager(this));

        List<CareTip> tips = buildTips();
        recyclerTips.setAdapter(new CareTipAdapter(tips));
    }

    private List<CareTip> buildTips() {
        List<CareTip> tips = new ArrayList<>();

        tips.add(new CareTip("浇水", "如何判断花卉需要浇水",
                "将手指插入土壤约2-3厘米深处，如果感觉干燥则需要浇水；也可观察叶片状态，轻微发软下垂通常是缺水信号。\n\n"
                + "浇水原则：见干见湿，浇则浇透。避免少量多次，应一次性浇至盆底排水孔有水流出。\n\n"
                + "夏季早晚浇水，冬季中午浇水。水温应与室温相近，避免冷水刺激根系。"));

        tips.add(new CareTip("浇水", "不同季节浇水频率",
                "春季（3-5月）：大多数花卉进入生长期，保持盆土微湿，一般2-3天浇一次。\n\n"
                + "夏季（6-8月）：蒸发量大，需每天检查，多数花卉需每天浇水1-2次，避开正午高温时段。\n\n"
                + "秋季（9-11月）：逐渐减少浇水频率，3-5天一次，帮助植物进入休眠准备。\n\n"
                + "冬季（12-2月）：多数植物休眠，保持盆土偏干，7-10天甚至更久浇一次。"));

        tips.add(new CareTip("光照", "室内花卉光照指南",
                "喜光植物（如月季、茉莉、三角梅）：需放在南向阳台或窗边，每天至少4-6小时直射光。\n\n"
                + "半阴植物（如兰花、杜鹃、红掌）：适合东向或西向窗台，明亮散射光即可，避免暴晒。\n\n"
                + "耐阴植物（如绿萝、龟背竹、蕨类）：可放在室内光线较弱处，但不能完全黑暗，需定期移到亮处补光。\n\n"
                + "提示：每隔1-2周转一次花盆方向，防止植株偏向一侧生长。"));

        tips.add(new CareTip("施肥", "花卉施肥基础原则",
                "\"薄肥勤施\"是家庭养花施肥的黄金法则。\n\n"
                + "生长期（春夏季）：每10-15天施一次稀薄液肥，浓度比说明书推荐值减半。\n\n"
                + "花期前后：花前增施磷钾肥促进开花，花期中停止施肥以免缩短花期，花后补充综合肥恢复体力。\n\n"
                + "休眠期（冬季）：停止施肥，此时植物代谢缓慢，施肥反而会烧伤根系。\n\n"
                + "常见肥料类型：氮肥促叶（观叶植物为主）、磷肥促花（开花植物为主）、钾肥壮根（通用）。"));

        tips.add(new CareTip("施肥", "自制有机肥方法",
                "淘米水：收集洗米水装入瓶中，密封发酵1-2周（每天开盖放气），稀释5-10倍后浇花，富含磷钾元素。\n\n"
                + "蛋壳粉：洗净蛋壳晒干后碾碎成粉，撒在盆土表面或拌入土壤，补充钙质。\n\n"
                + "茶叶渣：喝剩的茶叶晾干后浅埋土中，改善土壤结构，适合喜酸植物如杜鹃、茶花。\n\n"
                + "注意：所有自制肥必须充分腐熟，否则会在土中继续发酵产生热量烧根。"));

        tips.add(new CareTip("修剪", "花卉修剪时机与方法",
                "春季修剪（3-4月）：剪去枯枝、病枝、弱枝和过密枝条，促进新芽萌发。\n\n"
                + "花后修剪：花开败后及时剪除残花，避免结籽消耗养分。月季等复花植物花后轻剪可促进二次开花。\n\n"
                + "休眠期修剪（冬季）：落叶后进行重剪整形，保留主干和主要分枝骨架。\n\n"
                + "修剪原则：剪口在芽点上方0.5cm处，45度斜剪，剪刀需消毒避免交叉感染。"));

        tips.add(new CareTip("修剪", "摘心打顶促进分枝",
                "摘心是指掐掉枝条顶端的生长点，可以打破顶端优势，促使侧芽萌发。\n\n"
                + "适用植物：矮牵牛、天竺葵、长寿花、菊花等观花植物，以及想让株型更饱满的观叶植物。\n\n"
                + "方法：在幼苗长到10-15cm时进行第一次摘心，之后侧枝长到8-10cm时可再次摘心。\n\n"
                + "注意：摘心后2-3天内不浇水，待伤口愈合后再正常养护。"));

        tips.add(new CareTip("病虫害", "常见虫害识别与防治",
                "蚜虫：绿色或黑色小虫聚集在嫩芽嫩叶上，导致叶片卷曲。用肥皂水（1:100）喷洒或吡虫啉药剂。\n\n"
                + "红蜘蛛：叶片出现黄白色细小斑点，叶背有细网。增加空气湿度+阿维菌素喷洒。\n\n"
                + "介壳虫：枝干上出现褐色小壳状突起。少量用酒精棉签擦除，大面积用噻嗪酮药剂。\n\n"
                + "小黑飞：盆土表面有黑色小飞虫。盆土覆盖细沙1cm厚，或用黄色粘虫板诱杀成虫。"));

        tips.add(new CareTip("病虫害", "常见病害预防与处理",
                "白粉病：叶片出现白色粉末状霉层，多发于通风不良环境。改善通风+三唑酮喷洒，严重叶片摘除销毁。\n\n"
                + "黑斑病：叶片出现黑色或褐色斑点，逐渐扩大导致落叶。避免叶面喷水+多菌灵或百菌清喷洒。\n\n"
                + "根腐病：根部腐烂发黑，植株萎蔫。立即脱盆剪去烂根，用多菌灵浸泡消毒后换新土重新上盆。\n\n"
                + "预防关键：通风良好、浇水不过量、定期检查、及时隔离病株。"));

        tips.add(new CareTip("盆土", "花卉换盆指南",
                "换盆时机：春季3-4月是最佳换盆时间，此时植物即将进入生长期，恢复最快。\n\n"
                + "换盆信号：根系从盆底孔长出、浇水后很快干透、盆土板结、植株明显大于花盆。\n\n"
                + "方法：新盆比旧盆大2-3cm即可（不宜过大），底部铺陶粒或碎瓦片做排水层，用新配制的营养土填充。\n\n"
                + "换后养护：浇透定根水，放在半阴处缓苗1-2周，期间不施肥，待新芽长出后再正常管理。"));

        tips.add(new CareTip("盆土", "常见花卉土壤配比",
                "通用营养土：园土4份 + 腐叶土4份 + 河沙2份，适合大多数花卉。\n\n"
                + "多肉/仙人掌用土：园土2份 + 粗砂5份 + 腐叶土2份 + 珍珠岩1份，保证透水透气。\n\n"
                + "兰花专用土：松树皮5份 + 水苔3份 + 碎木炭1份 + 珍珠岩1份，疏松透气不积水。\n\n"
                + "喜酸植物土（杜鹃/茶花/栀子）：腐叶土5份 + 泥炭土3份 + 河沙2份 + 少量硫磺粉调酸。"));

        return tips;
    }

    // ── 数据模型 ──

    static class CareTip {
        String category;
        String title;
        String content;

        CareTip(String category, String title, String content) {
            this.category = category;
            this.title = title;
            this.content = content;
        }
    }

    // ── 适配器 ──

    class CareTipAdapter extends RecyclerView.Adapter<CareTipAdapter.VH> {
        private final List<CareTip> tips;

        CareTipAdapter(List<CareTip> tips) {
            this.tips = tips;
        }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int viewType) {
            View v = getLayoutInflater().inflate(R.layout.item_care_tip, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH holder, int position) {
            CareTip tip = tips.get(position);
            holder.tvTitle.setText(tip.title);
            holder.tvCategory.setText(tip.category);
            holder.tvContent.setText(tip.content);

            holder.itemView.setOnClickListener(v -> {
                if (holder.tvContent.getVisibility() == View.GONE) {
                    holder.tvContent.setVisibility(View.VISIBLE);
                    holder.tvExpandHint.setText("点击收起 «");
                } else {
                    holder.tvContent.setVisibility(View.GONE);
                    holder.tvExpandHint.setText("点击查看详情 ›");
                }
            });
        }

        @Override
        public int getItemCount() {
            return tips.size();
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvCategory, tvContent, tvExpandHint;

            VH(View itemView) {
                super(itemView);
                tvTitle = itemView.findViewById(R.id.tv_tip_title);
                tvCategory = itemView.findViewById(R.id.tv_tip_category);
                tvContent = itemView.findViewById(R.id.tv_tip_content);
                tvExpandHint = itemView.findViewById(R.id.tv_expand_hint);
            }
        }
    }
}
