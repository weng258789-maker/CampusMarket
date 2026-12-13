CREATE TABLE IF NOT EXISTS members (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  username VARCHAR(24) NOT NULL UNIQUE,
  nickname VARCHAR(20) NOT NULL,
  pass_hash VARCHAR(100) NOT NULL
);
CREATE TABLE IF NOT EXISTS items (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  seller_id BIGINT NOT NULL,
  title VARCHAR(48) NOT NULL,
  category VARCHAR(12) NOT NULL,
  quality VARCHAR(12) NOT NULL,
  price DECIMAL(10,2) NOT NULL CHECK (price > 0),
  place VARCHAR(40) NOT NULL,
  detail VARCHAR(500) NOT NULL,
  art VARCHAR(20) NOT NULL,
  photo MEDIUMTEXT,
  state VARCHAR(12) NOT NULL DEFAULT 'LISTED',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (seller_id) REFERENCES members(id),
  INDEX idx_market(state,category,id),
  INDEX idx_seller(seller_id,id)
);
CREATE TABLE IF NOT EXISTS trades (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  buyer_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL,
  amount DECIMAL(10,2) NOT NULL,
  status VARCHAR(12) NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (buyer_id) REFERENCES members(id),
  FOREIGN KEY (item_id) REFERENCES items(id),
  INDEX idx_buyer(buyer_id,id),
  INDEX idx_trade_item(item_id)
);
CREATE TABLE IF NOT EXISTS stars (
  member_id BIGINT NOT NULL,
  item_id BIGINT NOT NULL,
  PRIMARY KEY(member_id,item_id),
  FOREIGN KEY (member_id) REFERENCES members(id),
  FOREIGN KEY (item_id) REFERENCES items(id)
);
