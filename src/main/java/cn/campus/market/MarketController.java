package cn.campus.market;

import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.Base64;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.beans.factory.annotation.Value;
import static cn.campus.market.Models.*;

@RestController
@RequestMapping("/api")
public class MarketController {
    private final MarketMapper db;
    private final MarketService service;
    private final boolean demo;
    public MarketController(MarketMapper db, MarketService service,@Value("${market.demo}") boolean demo) {
        this.db=db; this.service=service; this.demo=demo;
    }

    record Result(Object data, String message) {}
    private Result ok(Object data) { return new Result(data,""); }
    private Profile current(HttpSession s) { return (Profile)s.getAttribute("user"); }
    private long uid(HttpSession s) {
        Profile u=current(s);
        if (u==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"请先登录");
        return u.id();
    }

    @GetMapping("/session")
    Result session(HttpSession s) {
        record SessionInfo(Profile user, boolean demo) {}
        return ok(new SessionInfo(current(s),demo));
    }

    @PostMapping("/{action:login|register}")
    Result login(@PathVariable String action,@RequestBody @Valid Credentials c,HttpServletRequest req) {
        Profile profile=service.authenticate(c,action.equals("register"));
        req.getSession().invalidate();
        req.getSession(true).setAttribute("user",profile);
        return ok(profile);
    }

    @PostMapping("/logout")
    Result logout(HttpSession s) { s.invalidate(); return ok(null); }

    @GetMapping("/items")
    Result items(HttpSession s,@RequestParam(defaultValue="") String q,
                 @RequestParam(defaultValue="") String category,@RequestParam(defaultValue="new") String sort,
                 @RequestParam(defaultValue="market") String scope) {
        long id=scope.equals("market") && current(s)==null ? 0 : uid(s);
        return ok(db.items(id,scope,category,q.strip(),sort));
    }

    @GetMapping(value="/items/{id}/photo",produces=MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> photo(@PathVariable long id) {
        String data=db.photo(id);
        if(data==null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok().header("X-Content-Type-Options","nosniff")
                .contentType(MediaType.IMAGE_JPEG).body(Base64.getDecoder().decode(data));
    }

    @PostMapping("/items")
    Result publish(HttpSession s,@RequestBody @Valid Listing p) { service.publish(uid(s),p); return ok(null); }

    @PostMapping("/items/{id}/{action:list|hide|buy|star|unstar}")
    Result itemAction(HttpSession s,@PathVariable long id,@PathVariable String action) {
        long user=uid(s);
        switch(action) {
            case "star" -> { if(db.star(user,id)!=1) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"未找到商品"); }
            case "unstar" -> db.unstar(user,id);
            case "buy" -> service.buy(user,id);
            default -> service.changeListing(user,id,action.equals("list"));
        }
        return ok(null);
    }

    @GetMapping("/trades")
    Result trades(HttpSession s) { return ok(db.trades(uid(s))); }

    @PostMapping("/trades/{id}/{action}")
    Result transition(HttpSession s,@PathVariable long id,@PathVariable String action) {
        service.transition(uid(s),id,action);
        return ok(null);
    }
}
