package cn.campus.market;

import java.math.BigDecimal;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import static cn.campus.market.Models.*;

@Component
@ConditionalOnProperty(name="market.demo",havingValue="true")
public class DemoData implements CommandLineRunner {
    private final MarketMapper db;
    private final MarketService service;
    public DemoData(MarketMapper db,MarketService service) {this.db=db;this.service=service;}

    @Transactional
    public void run(String... args) {
        if (db.member("seller")!=null || db.member("buyer")!=null) return;
        var a=service.authenticate(new Credentials("seller","campus88","小林同学"),true);
        var b=service.authenticate(new Credentials("buyer","campus88","阿柚"),true);
        add(a,"复古蓝牙小音箱","数码","轻微使用","65","北门便利店","放在书桌上听歌很合适，旋钮调音量，附充电线。","radio");
        add(b,"轻量通勤双肩包","生活","几乎全新","49","图书馆南门","可放 14 英寸笔记本，双侧有水杯袋。","bag");
        add(a,"室内外通用篮球 7 号","运动","轻微使用","42","东区篮球场","手感偏软，气嘴完好，送一根气针。","ball");
        add(b,"机械键盘 68 键","数码","几乎全新","128","一食堂门口","茶轴，奶白配色，带原装连接线和拔键器。","keyboard");
        add(a,"宿舍可调光桌灯","生活","轻微使用","35","西区宿舍楼下","三档亮度，角度可调，适合晚上自习。","lamp");
        add(b,"计算机专业教材三本","书籍","轻微使用","28","图书馆南门","数据结构、计算机网络和操作系统，少量铅笔批注。","books");
        add(a,"拍立得迷你相机","数码","几乎全新","269","学生活动中心","只用过两次，带手绳和收纳袋。相纸需要自备。","camera");
        add(a,"无线降噪头戴式耳机","数码","几乎全新","189","图书馆南门","自习用的耳机，耳罩干净，无明显划痕。带充电线和收纳盒，可当面试听。","headphones");
    }
    private void add(Profile owner,String title,String category,String quality,String price,String place,String detail,String art) {
        db.publish(owner.id(),new Listing(title,category,quality,new BigDecimal(price),place,detail,null),art);
    }
}
