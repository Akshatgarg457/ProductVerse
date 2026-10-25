# CustomMarket Database ER Diagram and Specification

## 1. Project Database Overview
**Project Name:** CustomMarket  
**Project Type:** Community-Driven Product Design & Customization Platform with an integrated E-Commerce Marketplace.

**Database Stack:** MySQL  
**ORM:** Spring Data JPA / Hibernate (Configuration pending)

## 2. Complete Entity List
1. `USER`
2. `CATEGORY`
3. `PRODUCT`
4. `PRODUCT_VARIANT`
5. `DESIGN`
6. `LIKE`
7. `COMMENT`
8. `REMIX`
9. `PRODUCT_VOTE`
10. `CART`
11. `CART_ITEM`
12. `ORDER`
13. `ORDER_ITEM`
14. `PAYMENT`

## 3. & 4. Entities Attributes & PK/FK Information

### 1. USER
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `name` | String | |
| `email` | String | UNIQUE |
| `username` | String | UNIQUE |
| `password` | String | |
| `profile_image`| String | Cloudinary URL |
| `role` | Enum/String | e.g., `USER`, `ADMIN` |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 2. CATEGORY
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `name` | String | UNIQUE |
| `description` | String | |
| `image_url` | String | Cloudinary URL |
| `active` | Boolean | |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 3. PRODUCT
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `category_id` | FK | References `CATEGORY.id` |
| `name` | String | |
| `description` | String | |
| `base_price` | Decimal | |
| `image_url` | String | Cloudinary URL |
| `customizable` | Boolean | |
| `active` | Boolean | |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 4. PRODUCT_VARIANT
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `product_id` | FK | References `PRODUCT.id` |
| `color` | String | |
| `size` | String | Nullable (Some products don't use size) |
| `price` | Decimal | |
| `stock` | Integer | |
| `image_url` | String | Cloudinary URL |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 5. DESIGN
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `product_id` | FK | References `PRODUCT.id` |
| `name` | String | |
| `thumbnail_url`| String | Cloudinary URL |
| `design_data` | JSON | Fabric.js canvas JSON |
| `visibility` | Enum/String | `PRIVATE`, `COMMUNITY` |
| `original_design_id`| FK | Self-references `DESIGN.id` |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 6. LIKE
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `design_id` | FK | References `DESIGN.id` |
| `created_at` | Timestamp | |

**Constraint:** UNIQUE(`user_id`, `design_id`) (A user can only like a design once)

### 7. COMMENT
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `design_id` | FK | References `DESIGN.id` |
| `content` | Text/String | |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 8. REMIX
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `original_design_id`| FK | References `DESIGN.id` |
| `remixed_design_id` | FK | References `DESIGN.id` |
| `created_at` | Timestamp | |

### 9. PRODUCT_VOTE
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `product_id` | FK (Optional) | References `PRODUCT.id` |
| `design_id` | FK (Optional) | References `DESIGN.id` |
| `created_at` | Timestamp | |

**Constraint:** Exactly ONE of `product_id` or `design_id` must be populated. Both cannot be NULL, and both cannot be populated simultaneously.

### 10. CART
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` (1:1 relation) |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 11. CART_ITEM
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `cart_id` | FK | References `CART.id` |
| `product_id` | FK | References `PRODUCT.id` |
| `design_id` | FK (Optional) | References `DESIGN.id` |
| `quantity` | Integer | |
| `price` | Decimal | |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 12. ORDER
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `user_id` | FK | References `USER.id` |
| `total_amount` | Decimal | |
| `status` | Enum/String | `PENDING`, `CONFIRMED`, `PROCESSING`, `SHIPPED`, `DELIVERED`, `CANCELLED` |
| `payment_status`| Enum/String | `PENDING`, `PAID`, `FAILED`, `REFUNDED` |
| `shipping_address`| String/Text | |
| `created_at` | Timestamp | |
| `updated_at` | Timestamp | |

### 13. ORDER_ITEM
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `order_id` | FK | References `ORDER.id` |
| `product_id` | FK | References `PRODUCT.id` |
| `design_id` | FK (Optional) | References `DESIGN.id` |
| `quantity` | Integer | |
| `price` | Decimal | Price at the time of purchase |
| `created_at` | Timestamp | |

### 14. PAYMENT
| Field | Type / Constraint | Note |
|-------|-------------------|------|
| `id` | PK | |
| `order_id` | FK | References `ORDER.id` (1:1 relation) |
| `transaction_id`| String | |
| `amount` | Decimal | |
| `payment_method`| String | |
| `status` | String | |
| `paid_at` | Timestamp | |
| `created_at` | Timestamp | |

## 5. Relationship Descriptions

- **USER:** Has many DESIGNs, LIKEs, COMMENTs, REMIXes, PRODUCT_VOTEs, ORDERs, and exactly ONE active CART.
- **CATEGORY:** Contains many PRODUCTs.
- **PRODUCT:** Can have many PRODUCT_VARIANTs. Base for many DESIGNs. Can receive PRODUCT_VOTEs. Can be added to many CART_ITEMs and ORDER_ITEMs.
- **DESIGN:** Receives many LIKEs, COMMENTs, PRODUCT_VOTEs. Can be applied to many CART_ITEMs and ORDER_ITEMs. Contains a self-referencing relationship for remixes (`original_design_id`).
- **CART:** Contains many CART_ITEMs.
- **ORDER:** Contains many ORDER_ITEMs. Processed via exactly one PAYMENT.

## 6. Community vs Marketplace Separation

This is a critical architectural distinction:
- **COMMUNITY Domain:** Contains `DESIGN`, `LIKE`, `COMMENT`, and `REMIX`. Features here revolve around social interaction, discovering concepts, sharing creativity, and providing feedback.
- **MARKETPLACE Domain:** Contains `PRODUCT`, `PRODUCT_VARIANT`, `PRODUCT_VOTE`, `CART`, `CART_ITEM`, `ORDER`, `ORDER_ITEM`, and `PAYMENT`. Features here are purely transactional (e-commerce).

**Important Note on Voting:** Voting (`PRODUCT_VOTE`) belongs strictly to the Marketplace. It is used to gauge interest in producing physical items out of concepts (either community designs or upcoming base products). Voting does *not* exist in the Community domain (where users just `LIKE`).

## 7. Remix Relationship Explanation

When a user remixes a design (e.g., "Design A"), the original "Design A" is NEVER modified. A completely new "Design B" is created.
The `REMIX` table explicitly records this action with:
- `original_design_id` = Design A
- `remixed_design_id` = Design B
This creates a clear historical trail: `DESIGN` --- `REMIX` --- `DESIGN`.

## 8. Customized Purchase Flow Explanation

The application supports purchasing both normal (off-the-shelf) products and customized ones. 
This is handled seamlessly in `CART_ITEM` and `ORDER_ITEM` by making the `design_id` Foreign Key optional (NULLable).
- **Normal Product Purchase:** `product_id` is populated; `design_id` is NULL.
- **Customized Product Purchase:** `product_id` is populated; `design_id` is also populated with the applied custom design.

## 9. Mermaid ER Diagram

```mermaid
erDiagram
    USER {
        int id PK
        string name
        string email
        string username
        string password
        string profile_image
        string role
        datetime created_at
        datetime updated_at
    }

    CATEGORY {
        int id PK
        string name
        string description
        string image_url
        boolean active
        datetime created_at
        datetime updated_at
    }

    PRODUCT {
        int id PK
        int category_id FK
        string name
        string description
        decimal base_price
        string image_url
        boolean customizable
        boolean active
        datetime created_at
        datetime updated_at
    }

    PRODUCT_VARIANT {
        int id PK
        int product_id FK
        string color
        string size
        decimal price
        int stock
        string image_url
        datetime created_at
        datetime updated_at
    }

    DESIGN {
        int id PK
        int user_id FK
        int product_id FK
        string name
        string thumbnail_url
        json design_data
        string visibility
        int original_design_id FK "Optional"
        datetime created_at
        datetime updated_at
    }

    LIKE {
        int id PK
        int user_id FK
        int design_id FK
        datetime created_at
    }

    COMMENT {
        int id PK
        int user_id FK
        int design_id FK
        string content
        datetime created_at
        datetime updated_at
    }

    REMIX {
        int id PK
        int user_id FK
        int original_design_id FK
        int remixed_design_id FK
        datetime created_at
    }

    PRODUCT_VOTE {
        int id PK
        int user_id FK
        int product_id FK "Optional"
        int design_id FK "Optional"
        datetime created_at
    }

    CART {
        int id PK
        int user_id FK
        datetime created_at
        datetime updated_at
    }

    CART_ITEM {
        int id PK
        int cart_id FK
        int product_id FK
        int design_id FK "Optional"
        int quantity
        decimal price
        datetime created_at
        datetime updated_at
    }

    ORDER {
        int id PK
        int user_id FK
        decimal total_amount
        string status
        string payment_status
        string shipping_address
        datetime created_at
        datetime updated_at
    }

    ORDER_ITEM {
        int id PK
        int order_id FK
        int product_id FK
        int design_id FK "Optional"
        int quantity
        decimal price
        datetime created_at
    }

    PAYMENT {
        int id PK
        int order_id FK
        string transaction_id
        decimal amount
        string payment_method
        string status
        datetime paid_at
        datetime created_at
    }

    %% Relationships
    USER ||--o{ DESIGN : creates
    USER ||--o{ LIKE : likes
    USER ||--o{ COMMENT : writes
    USER ||--o{ REMIX : remixes
    USER ||--o{ PRODUCT_VOTE : casts
    USER ||--|| CART : has
    USER ||--o{ ORDER : places

    CATEGORY ||--o{ PRODUCT : contains

    PRODUCT ||--o{ PRODUCT_VARIANT : has
    PRODUCT ||--o{ DESIGN : base_for
    PRODUCT ||--o{ PRODUCT_VOTE : receives
    PRODUCT ||--o{ CART_ITEM : added_to
    PRODUCT ||--o{ ORDER_ITEM : ordered_in

    DESIGN ||--o{ LIKE : receives
    DESIGN ||--o{ COMMENT : has
    DESIGN ||--o{ REMIX : original_of
    DESIGN ||--o{ REMIX : result_of
    DESIGN ||--o{ PRODUCT_VOTE : receives
    DESIGN ||--o{ CART_ITEM : added_to
    DESIGN ||--o{ ORDER_ITEM : ordered_in
    DESIGN ||--o| DESIGN : derived_from

    CART ||--o{ CART_ITEM : contains
    ORDER ||--o{ ORDER_ITEM : contains
    ORDER ||--|| PAYMENT : paid_via
```
