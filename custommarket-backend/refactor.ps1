$basePath = "C:\7th sem\Major\custommarket-backend\custommarket-backend\src\main\java\com\custommarket\backend"

# Delete all subdirectories
Get-ChildItem -Path $basePath -Directory | Remove-Item -Recurse -Force

# Packages to create
$packages = @("config", "controller", "dto", "model", "repository", "service", "security", "exception")

foreach ($pkg in $packages) {
    New-Item -Path "$basePath\$pkg" -ItemType Directory -Force | Out-Null
}

# Helper function to create file
function Create-JavaFile {
    param (
        [string]$PackageName,
        [string]$ClassName,
        [string]$Type = "class"
    )
    $filePath = "$basePath\$PackageName\$ClassName.java"
    
    $extends = ""
    if ($ClassName -eq "ResourceNotFoundException") {
        $extends = " extends RuntimeException"
    }

    $content = "package com.custommarket.backend.$PackageName;`n`npublic $Type $ClassName$extends {`n}`n"
    if ($Type -eq "interface") {
        $content = "package com.custommarket.backend.$PackageName;`n`npublic interface $ClassName {`n}`n"
    }
    Set-Content -Path $filePath -Value $content
}

# 1. CONFIG
Create-JavaFile "config" "SecurityConfig"
Create-JavaFile "config" "CorsConfig"

# 2. CONTROLLER
$controllers = @("AuthController", "UserController", "CategoryController", "ProductController", "DesignController", "CommunityController", "MarketplaceController", "CartController", "OrderController", "PaymentController", "AdminController", "AnalyticsController", "ChatbotController")
foreach ($c in $controllers) {
    Create-JavaFile "controller" $c
}

# 3. DTO
$dtos = @("LoginRequest", "RegisterRequest", "AuthResponse", "UserResponse", "UpdateUserRequest", "CategoryRequest", "CategoryResponse", "ProductRequest", "ProductResponse", "DesignRequest", "UpdateDesignRequest", "DesignResponse", "CommentRequest", "CommentResponse", "ProductVoteRequest", "ProductVoteResponse", "CartItemRequest", "CartResponse", "CreateOrderRequest", "OrderResponse", "PaymentRequest", "PaymentResponse", "ChatMessageRequest", "ChatMessageResponse", "AdminDashboardResponse")
foreach ($d in $dtos) {
    Create-JavaFile "dto" $d
}

# 4. MODEL
$models = @("User", "Category", "Product", "ProductVariant", "Design", "Like", "Comment", "Remix", "ProductVote", "Cart", "CartItem", "Order", "OrderItem", "Payment")
foreach ($m in $models) {
    Create-JavaFile "model" $m
}

# 5. REPOSITORY
$repositories = @("UserRepository", "CategoryRepository", "ProductRepository", "ProductVariantRepository", "DesignRepository", "LikeRepository", "CommentRepository", "RemixRepository", "ProductVoteRepository", "CartRepository", "CartItemRepository", "OrderRepository", "OrderItemRepository", "PaymentRepository")
foreach ($r in $repositories) {
    Create-JavaFile "repository" $r "interface"
}

# 6. SERVICE
$services = @("AuthService", "UserService", "CategoryService", "ProductService", "DesignService", "CommunityService", "MarketplaceService", "CartService", "OrderService", "PaymentService", "AdminService", "AnalyticsService", "ChatbotService")
foreach ($s in $services) {
    Create-JavaFile "service" $s
}

# 7. SECURITY
Create-JavaFile "security" "JwtService"
Create-JavaFile "security" "JwtAuthenticationFilter"
Create-JavaFile "security" "CustomUserDetailsService"

# 8. EXCEPTION
Create-JavaFile "exception" "GlobalExceptionHandler"
Create-JavaFile "exception" "ResourceNotFoundException"
