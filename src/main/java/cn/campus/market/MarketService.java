package cn.campus.market;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.springframework.http.HttpStatus.*;
import static cn.campus.market.Models.*;

@Service
public class MarketService {
    private final MarketMapper db;
    private final BCryptPasswordEncoder bcrypt = new BCryptPasswordEncoder();
    private static final Map<String,String> ICONS = Map.of("数码","camera","书籍","books","生活","lamp","运动","ball");

    public MarketService(MarketMapper db) { this.db = db; }

    public Profile authenticate(Credentials c, boolean signup) {
        String name = c.username().toLowerCase(Locale.ROOT);
        if (c.password().getBytes(StandardCharsets.UTF_8).length > 72)
            throw new ResponseStatusException(BAD_REQUEST,"密码不能超过 72 个字节");
        if (signup) {
            String nick = c.nickname()==null || c.nickname().isBlank() ? name : c.nickname().strip();
            db.register(name,nick,bcrypt.encode(c.password()));
        }
        Member m = db.member(name);
        if (m==null || !bcrypt.matches(c.password(),m.passHash()))
            throw new ResponseStatusException(UNAUTHORIZED,"账号或密码不正确");
        return new Profile(m.id(),m.username(),m.nickname());
    }

    public void publish(long uid, Listing p) {
        if (p.photo()!=null) {
            try {
                byte[] bytes=Base64.getDecoder().decode(p.photo());
                if (bytes.length<4 || bytes[0]!=(byte)255 || bytes[1]!=(byte)216 ||
                    bytes[bytes.length-2]!=(byte)255 || bytes[bytes.length-1]!=(byte)217)
                    throw new IllegalArgumentException();
            } catch (IllegalArgumentException e) {
                throw new ResponseStatusException(BAD_REQUEST,"请上传有效的 JPEG 图片");
            }
        }
        db.publish(uid,p,ICONS.get(p.category()));
    }

    public void changeListing(long uid,long id,boolean list) {
        if (db.changeListing(uid,id,list?"OFF":"LISTED",list?"LISTED":"OFF")!=1)
            throw new ResponseStatusException(CONFLICT,"仅卖家可上下架未交易的商品");
    }

    @Transactional
    public void buy(long uid,long id) {
        // 条件更新与插入订单在同一事务，竞争者只能有一个更新成功。
        if (db.reserve(uid,id)!=1 || db.createTrade(uid,id)!=1)
            throw new ResponseStatusException(CONFLICT,"商品已不可购买，或是你自己的发布");
    }

    @Transactional
    public void transition(long uid,long id,String action) {
        Trade t=db.trade(id);
        if (t==null || (uid!=t.buyerId() && uid!=t.sellerId()))
            throw new ResponseStatusException(NOT_FOUND,"未找到订单");
        boolean buyer=uid==t.buyerId();
        String next=switch(action) {
            case "confirm" -> !buyer && t.status().equals("PENDING") ? "CONFIRMED" : null;
            case "cancel" -> Set.of("PENDING","CONFIRMED").contains(t.status()) ? "CANCELLED" : null;
            case "complete" -> buyer && t.status().equals("CONFIRMED") ? "COMPLETED" : null;
            default -> null;
        };
        if (next==null || db.advance(id,t.status(),next)!=1)
            throw new ResponseStatusException(CONFLICT,"当前身份或订单状态不允许此操作，请刷新后再试");
        if (!next.equals("CONFIRMED") && db.release(t.itemId(),next.equals("COMPLETED")?"SOLD":"LISTED")!=1)
            throw new ResponseStatusException(CONFLICT,"商品状态已改变，操作已回滚");
    }
}
