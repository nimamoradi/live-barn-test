DROP TABLE IF EXISTS sushi;
CREATE TABLE sushi (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(30),
    time_to_make INT DEFAULT NULL
);

DROP TABLE IF EXISTS sushi_order;
CREATE TABLE sushi_order (
    id INT AUTO_INCREMENT PRIMARY KEY,
    status_id INT NOT NULL,
    sushi_id INT NOT NULL,
    createdAt TIMESTAMP NOT NULL default CURRENT_TIMESTAMP
);

DROP TABLE IF EXISTS status;
CREATE TABLE status (
    id INT AUTO_INCREMENT PRIMARY KEY,
name VARCHAR(30) NOT NULL
);

DROP TABLE IF EXISTS order_progress;
CREATE TABLE order_progress (
    order_id INT PRIMARY KEY,
    time_spent INT DEFAULT 0,
    FOREIGN KEY (order_id) REFERENCES sushi_order(id) ON DELETE CASCADE
);