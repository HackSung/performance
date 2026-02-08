-- Performance Demo Database Initialization Script

-- Create sample tables for performance testing

-- User table for basic CRUD operations
CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL,
    password VARCHAR(255) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username),
    INDEX idx_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Product table for e-commerce simulation
CREATE TABLE IF NOT EXISTS products (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DECIMAL(10, 2) NOT NULL,
    stock INT DEFAULT 0,
    category VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_category (category),
    INDEX idx_price (price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Order table for transaction testing
CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    total_amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) DEFAULT 'PENDING',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (user_id) REFERENCES users(id),
    INDEX idx_user_id (user_id),
    INDEX idx_status (status),
    INDEX idx_created_at (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Order items table
CREATE TABLE IF NOT EXISTS order_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    FOREIGN KEY (order_id) REFERENCES orders(id),
    FOREIGN KEY (product_id) REFERENCES products(id),
    INDEX idx_order_id (order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Insert sample data for testing
INSERT INTO users (username, email, password) VALUES
('testuser1', 'test1@example.com', 'password123'),
('testuser2', 'test2@example.com', 'password123'),
('testuser3', 'test3@example.com', 'password123'),
('testuser4', 'test4@example.com', 'password123'),
('testuser5', 'test5@example.com', 'password123');

INSERT INTO products (name, description, price, stock, category) VALUES
('Laptop Pro', 'High-performance laptop for professionals', 1299.99, 100, 'Electronics'),
('Wireless Mouse', 'Ergonomic wireless mouse', 49.99, 500, 'Electronics'),
('USB-C Hub', '7-in-1 USB-C hub', 79.99, 200, 'Electronics'),
('Mechanical Keyboard', 'RGB mechanical keyboard', 149.99, 150, 'Electronics'),
('Monitor 27inch', '4K UHD monitor', 399.99, 80, 'Electronics'),
('Headphones', 'Noise-canceling headphones', 299.99, 120, 'Electronics'),
('Webcam HD', '1080p webcam', 89.99, 300, 'Electronics'),
('SSD 1TB', 'NVMe SSD drive', 129.99, 250, 'Storage'),
('External HDD', '2TB external hard drive', 79.99, 180, 'Storage'),
('RAM 16GB', 'DDR5 RAM module', 89.99, 400, 'Components');
