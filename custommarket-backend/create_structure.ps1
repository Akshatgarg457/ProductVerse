$baseDir = "c:\7th sem\Major\custommarket-backend\custommarket-backend\src\main\java\com\custommarket\backend"

function New-JavaClass {
    param(
        [string]$subPackage,
        [string]$className,
        [switch]$isInterface
    )
    $dir = Join-Path $baseDir $subPackage.Replace('.', '\')
    if (-not (Test-Path $dir)) {
        New-Item -ItemType Directory -Force -Path $dir | Out-Null
    }
    $file = Join-Path $dir "$className.java"
    $pkg = "com.custommarket.backend"
    if ($subPackage) {
        $pkg = "com.custommarket.backend.$($subPackage.Replace('\', '.'))"
    }
    $type = if ($isInterface) { "interface" } else { "class" }
    $content = "package $pkg;`r`n`r`npublic $type $className {`r`n}`r`n"
    Set-Content -Path $file -Value $content
}

# Config
New-JavaClass -subPackage "config" -className "SecurityConfig"
New-JavaClass -subPackage "config" -className "CorsConfig"

# Security
New-JavaClass -subPackage "security" -className "JwtService"
New-JavaClass -subPackage "security" -className "JwtAuthenticationFilter"
New-JavaClass -subPackage "security" -className "CustomUserDetailsService"

# Common
New-JavaClass -subPackage "common.exception" -className "GlobalExceptionHandler"
New-JavaClass -subPackage "common.response" -className "ApiResponse"

# Auth
New-JavaClass -subPackage "auth.controller" -className "AuthController"
New-JavaClass -subPackage "auth.dto" -className "LoginRequest"
New-JavaClass -subPackage "auth.dto" -className "RegisterRequest"
New-JavaClass -subPackage "auth.dto" -className "AuthResponse"
New-JavaClass -subPackage "auth.service" -className "AuthService"

# User
New-JavaClass -subPackage "user.controller" -className "UserController"
New-JavaClass -subPackage "user.dto" -className "UserResponse"
New-JavaClass -subPackage "user.dto" -className "UpdateUserRequest"
New-JavaClass -subPackage "user.entity" -className "User"
New-JavaClass -subPackage "user.repository" -className "UserRepository" -isInterface
New-JavaClass -subPackage "user.service" -className "UserService"

# Product
New-JavaClass -subPackage "product.controller" -className "ProductController"
New-JavaClass -subPackage "product.dto" -className "ProductRequest"
New-JavaClass -subPackage "product.dto" -className "ProductResponse"
New-JavaClass -subPackage "product.entity" -className "Product"
New-JavaClass -subPackage "product.repository" -className "ProductRepository" -isInterface
New-JavaClass -subPackage "product.service" -className "ProductService"

# Design
New-JavaClass -subPackage "design.controller" -className "DesignController"
New-JavaClass -subPackage "design.dto" -className "CreateDesignRequest"
New-JavaClass -subPackage "design.dto" -className "UpdateDesignRequest"
New-JavaClass -subPackage "design.dto" -className "DesignResponse"
New-JavaClass -subPackage "design.entity" -className "Design"
New-JavaClass -subPackage "design.repository" -className "DesignRepository" -isInterface
New-JavaClass -subPackage "design.service" -className "DesignService"

# Community
New-JavaClass -subPackage "community.controller" -className "CommunityController"
New-JavaClass -subPackage "community.dto" -className "LikeRequest"
New-JavaClass -subPackage "community.dto" -className "CommentRequest"
New-JavaClass -subPackage "community.dto" -className "CommentResponse"
New-JavaClass -subPackage "community.entity" -className "Like"
New-JavaClass -subPackage "community.entity" -className "Comment"
New-JavaClass -subPackage "community.entity" -className "Remix"
New-JavaClass -subPackage "community.repository" -className "LikeRepository" -isInterface
New-JavaClass -subPackage "community.repository" -className "CommentRepository" -isInterface
New-JavaClass -subPackage "community.repository" -className "RemixRepository" -isInterface
New-JavaClass -subPackage "community.service" -className "CommunityService"

# Marketplace
New-JavaClass -subPackage "marketplace.controller" -className "MarketplaceController"
New-JavaClass -subPackage "marketplace.dto" -className "ProductVoteRequest"
New-JavaClass -subPackage "marketplace.dto" -className "ProductVoteResponse"
New-JavaClass -subPackage "marketplace.entity" -className "ProductVote"
New-JavaClass -subPackage "marketplace.repository" -className "ProductVoteRepository" -isInterface
New-JavaClass -subPackage "marketplace.service" -className "MarketplaceService"

# Cart
New-JavaClass -subPackage "cart.controller" -className "CartController"
New-JavaClass -subPackage "cart.dto" -className "CartItemRequest"
New-JavaClass -subPackage "cart.dto" -className "CartResponse"
New-JavaClass -subPackage "cart.entity" -className "Cart"
New-JavaClass -subPackage "cart.entity" -className "CartItem"
New-JavaClass -subPackage "cart.repository" -className "CartRepository" -isInterface
New-JavaClass -subPackage "cart.repository" -className "CartItemRepository" -isInterface
New-JavaClass -subPackage "cart.service" -className "CartService"

# Order
New-JavaClass -subPackage "order.controller" -className "OrderController"
New-JavaClass -subPackage "order.dto" -className "CreateOrderRequest"
New-JavaClass -subPackage "order.dto" -className "OrderResponse"
New-JavaClass -subPackage "order.entity" -className "Order"
New-JavaClass -subPackage "order.entity" -className "OrderItem"
New-JavaClass -subPackage "order.repository" -className "OrderRepository" -isInterface
New-JavaClass -subPackage "order.repository" -className "OrderItemRepository" -isInterface
New-JavaClass -subPackage "order.service" -className "OrderService"

# Payment
New-JavaClass -subPackage "payment.controller" -className "PaymentController"
New-JavaClass -subPackage "payment.dto" -className "PaymentRequest"
New-JavaClass -subPackage "payment.dto" -className "PaymentResponse"
New-JavaClass -subPackage "payment.entity" -className "Payment"
New-JavaClass -subPackage "payment.repository" -className "PaymentRepository" -isInterface
New-JavaClass -subPackage "payment.service" -className "PaymentService"

# Analytics
New-JavaClass -subPackage "analytics.controller" -className "AnalyticsController"
New-JavaClass -subPackage "analytics.service" -className "AnalyticsService"
New-Item -ItemType Directory -Force -Path (Join-Path $baseDir "analytics\dto") | Out-Null

# Chatbot
New-JavaClass -subPackage "chatbot.controller" -className "ChatbotController"
New-JavaClass -subPackage "chatbot.dto" -className "ChatMessageRequest"
New-JavaClass -subPackage "chatbot.dto" -className "ChatMessageResponse"
New-JavaClass -subPackage "chatbot.service" -className "ChatbotService"

# Admin
New-JavaClass -subPackage "admin.controller" -className "AdminController"
New-JavaClass -subPackage "admin.dto" -className "AdminDashboardResponse"
New-JavaClass -subPackage "admin.service" -className "AdminService"
