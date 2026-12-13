package cn.campus.market;

import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import com.fasterxml.jackson.databind.*;
import java.util.*;
import java.util.concurrent.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties={"spring.datasource.url=${TEST_URL:jdbc:h2:mem:market;MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1}",
    "spring.datasource.username=${TEST_USER:sa}","spring.datasource.password=${TEST_PASS:}","market.demo=false"})
@AutoConfigureMockMvc
class MarketTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    MockHttpSession seller,buyer,other;
    long item;
    String path;
    String key;

    String auth(String name) {return "{\"username\":\""+name+"\",\"password\":\"testing88\"}";}
    MockHttpSession signup(String name) throws Exception {
        return (MockHttpSession)mvc.perform(post("/api/register").contentType("application/json").content(auth(name)))
            .andExpect(status().isOk()).andReturn().getRequest().getSession();
    }
    int send(MockHttpSession who,String path,String payload) throws Exception {
        return mvc.perform(post("/api/"+path).session(who).contentType("application/json").content(payload))
            .andReturn().getResponse().getStatus();
    }
    int act(MockHttpSession who,String path) throws Exception {return send(who,path,"{}");}
    JsonNode read(MockHttpSession who,String path) throws Exception {
        return json.readTree(mvc.perform(get("/api/"+path).session(who)).andExpect(status().isOk())
            .andReturn().getResponse().getContentAsByteArray()).get("data");
    }
    String body(String price) {
        return """
        {"title":"%s","category":"书籍","price":%s,"quality":"全新","place":"南门","detail":"教材"}
        """.formatted(key,price);
    }
    @BeforeEach void create() throws Exception {
        key=UUID.randomUUID().toString().substring(0,8);
        seller=signup("s"+key); buyer=signup("b"+key); other=signup("o"+key);
        assertEquals(200,send(seller,"items",body("19.90")));
        item=read(seller,"items?scope=mine").get(0).get("id").asLong();
        path="items/"+item+"/";
    }
    @Test void accountsAndValidation() throws Exception {
        assertEquals(409,send(other,"register",auth("s"+key)));
        assertEquals(400,send(seller,"items",body("-1")));
        assertEquals(401,send(new MockHttpSession(),"items",body("1")));
        assertEquals(401,send(other,"login",auth("s"+key).replace("testing88","incorrect88")));
        assertEquals(200,act(seller,"logout"));
        assertEquals(200,send(new MockHttpSession(),"login",auth("s"+key)));
    }
    @Test void browseStarsAndListing() throws Exception {
        assertEquals(1,read(buyer,"items?q="+key+"&category=书籍&sort=low").size());
        assertEquals(0,read(buyer,"items?q="+key+"&category=数码").size());
        assertEquals(200,act(buyer,path+"star"));
        assertTrue(read(buyer,"items?scope=stars").get(0).get("starred").asBoolean());
        assertEquals(200,act(buyer,path+"unstar"));
        assertEquals(0,read(buyer,"items?scope=stars").size());
        assertEquals(409,act(buyer,path+"hide"));
        assertEquals(200,act(seller,path+"hide"));
        assertEquals(409,act(buyer,path+"buy"));
        assertEquals(200,act(seller,path+"list"));
    }
    @Test void handoverAndRoles() throws Exception {
        assertEquals(409,act(seller,path+"buy"));
        assertEquals(200,act(buyer,path+"buy"));
        assertEquals(409,act(seller,path+"hide"));
        JsonNode order=read(buyer,"trades").get(0);
        assertEquals(19.9,order.get("amount").asDouble());
        String t="trades/"+order.get("id").asLong()+"/";
        assertEquals(0,read(other,"trades").size());
        assertEquals(404,act(other,t+"cancel"));
        assertEquals(409,act(buyer,t+"complete"));
        assertEquals(409,act(buyer,t+"confirm"));
        assertEquals(200,act(seller,t+"confirm"));
        assertEquals(409,act(seller,t+"complete"));
        assertEquals(200,act(buyer,t+"complete"));
        assertEquals(409,act(seller,t+"cancel"));
        assertEquals("SOLD",read(seller,"items?scope=mine").get(0).get("state").asText());
    }
    @Test void twoBuyersAndCancellation() throws Exception {
        var gate=new CountDownLatch(1);
        try(var pool=Executors.newFixedThreadPool(2)) {
            var a=pool.submit(()->{gate.await();return act(buyer,path+"buy");});
            var b=pool.submit(()->{gate.await();return act(other,path+"buy");});
            gate.countDown();
            assertEquals(Set.of(200,409),Set.of(a.get(10,TimeUnit.SECONDS),b.get(10,TimeUnit.SECONDS)));
        }
        var orders=read(seller,"trades");
        assertEquals(1,orders.size());
        assertEquals(200,act(seller,"trades/"+orders.get(0).get("id").asLong()+"/cancel"));
        assertEquals(200,act(other,path+"buy"));
        assertEquals(2,read(seller,"trades").size());
    }
}
