package cn.campus.market;

import org.apache.ibatis.annotations.*;
import java.util.List;
import static cn.campus.market.Models.*;

@Mapper
public interface MarketMapper {
    @Select("SELECT * FROM members WHERE username=#{name}")
    Member member(String name);

    @Insert("INSERT INTO members(username,nickname,pass_hash) VALUES(#{name},#{nick},#{hash})")
    void register(String name, String nick, String hash);

    @Insert("""
        INSERT INTO items(seller_id,title,category,quality,price,place,detail,art,photo)
        VALUES(#{uid},#{p.title},#{p.category},#{p.quality},#{p.price},#{p.place},#{p.detail},#{art},#{p.photo})
        """)
    void publish(long uid, Listing p, String art);

    @Select("""
        <script>
        SELECT i.id,i.seller_id,m.nickname AS seller,i.title,i.category,i.quality,i.price,i.place,
               i.detail,i.art,(i.photo IS NOT NULL) AS has_photo,i.state,i.created_at,(s.member_id IS NOT NULL) AS starred
        FROM items i JOIN members m ON m.id=i.seller_id
        LEFT JOIN stars s ON s.item_id=i.id AND s.member_id=#{uid}
        WHERE 1=1
        <choose>
          <when test="scope == 'mine'"> AND i.seller_id=#{uid}</when>
          <when test="scope == 'stars'"> AND s.member_id IS NOT NULL</when>
          <otherwise> AND i.state='LISTED'</otherwise>
        </choose>
        <if test="category != ''"> AND i.category=#{category}</if>
        <if test="q != ''"> AND (LOCATE(LOWER(#{q}),LOWER(i.title))>0 OR LOCATE(LOWER(#{q}),LOWER(i.detail))>0)</if>
        <choose>
          <when test="sort == 'low'"> ORDER BY i.price ASC,i.id DESC</when>
          <when test="sort == 'high'"> ORDER BY i.price DESC,i.id DESC</when>
          <otherwise> ORDER BY i.id DESC</otherwise>
        </choose>
        LIMIT 200
        </script>
        """)
    List<Item> items(long uid,String scope,String category,String q,String sort);

    @Select("SELECT photo FROM items WHERE id=#{id}")
    String photo(long id);

    @Insert("INSERT INTO stars(member_id,item_id) SELECT #{uid},id FROM items WHERE id=#{id}")
    int star(long uid,long id);

    @Delete("DELETE FROM stars WHERE member_id=#{uid} AND item_id=#{id}")
    void unstar(long uid,long id);

    @Update("UPDATE items SET state=#{to} WHERE id=#{id} AND seller_id=#{uid} AND state=#{from}")
    int changeListing(long uid,long id,String from,String to);

    @Update("UPDATE items SET state='HELD' WHERE id=#{id} AND state='LISTED' AND seller_id!=#{uid}")
    int reserve(long uid,long id);

    @Insert("INSERT INTO trades(buyer_id,item_id,amount) SELECT #{uid},id,price FROM items WHERE id=#{id}")
    int createTrade(long uid,long id);

    String TRADES = """
        SELECT t.id,t.item_id,t.buyer_id,i.seller_id,b.nickname AS buyer,m.nickname AS seller,
               i.title,i.place,i.art,(i.photo IS NOT NULL) AS has_photo,t.amount,t.status,t.created_at
        FROM trades t JOIN items i ON i.id=t.item_id
        JOIN members b ON b.id=t.buyer_id JOIN members m ON m.id=i.seller_id
        """;

    @Select(TRADES+" WHERE t.buyer_id=#{uid} OR i.seller_id=#{uid} ORDER BY t.id DESC")
    List<Trade> trades(long uid);

    @Select(TRADES+" WHERE t.id=#{id}")
    Trade trade(long id);

    @Update("UPDATE trades SET status=#{to} WHERE id=#{id} AND status=#{from}")
    int advance(long id,String from,String to);

    @Update("UPDATE items SET state=#{state} WHERE id=#{id} AND state='HELD'")
    int release(long id,String state);
}
