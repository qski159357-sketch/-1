<template>
  <!-- ==================== 未登录：4 角色统一登录 / 注册页 ==================== -->
  <div v-if="!currentUser" class="auth-wrap">
    <div class="auth-card">
      <div style="text-align:center;margin-bottom:14px;">
        <div style="font-size:26px;font-weight:800;color:#0f172a;">🍱 智膳校园</div>
        <div class="muted" style="margin-top:4px;">校园用餐 · 外卖配送 · 食堂点评 · 多角色协同平台</div>
      </div>

      <div style="display:flex;gap:8px;margin-bottom:12px;">
        <button class="btn" :class="authMode === 'login' ? '' : 'secondary'" style="flex:1;" @click="authMode = 'login'">账号登录</button>
        <button class="btn" :class="authMode === 'register' ? '' : 'secondary'" style="flex:1;" @click="authMode = 'register'">新成员注册</button>
      </div>

      <!-- 登录表单 -->
      <div v-if="authMode === 'login'">
        <div class="muted" style="font-weight:600;">选择您的登录身份（点击自动填入演示账号）</div>
        <div class="role-grid">
          <div
            v-for="r in roleDefs"
            :key="r.code"
            class="role-tile"
            :class="{ active: loginForm.role === r.code }"
            @click="pickRole(r)"
          >
            <div style="font-size:20px;">{{ r.icon }}</div>
            <div style="margin-top:4px;">{{ r.label }}</div>
          </div>
        </div>

        <div class="form-row">
          <label>用户名</label>
          <input class="input" v-model="loginForm.username" placeholder="请输入用户名" @keyup.enter="handleLogin" />
        </div>
        <div class="form-row">
          <label>密码</label>
          <input class="input" type="password" v-model="loginForm.password" placeholder="请输入密码" @keyup.enter="handleLogin" />
        </div>
        <button class="btn" style="width:100%;margin-top:6px;padding:10px;" @click="handleLogin">
          以「{{ roleLabel(loginForm.role) }}」身份登录
        </button>

        <div style="margin-top:14px;padding:10px;background:#f8fafc;border-radius:10px;font-size:12px;color:#475569;">
          <div><strong>演示账号一览：</strong></div>
          <div>🎓 学生：<code>student</code> / <code>123456</code>　　🛵 配送员：<code>rider</code> / <code>123456</code></div>
          <div>🏪 商家：<code>merchant</code> / <code>123456</code>　🛡️ 管理员：<code>admin</code> / <code>admin123</code></div>
        </div>
      </div>

      <!-- 注册表单 -->
      <div v-else>
        <div class="form-row" style="display:flex;align-items:center;gap:14px;background:#f8fafc;padding:10px 12px;border-radius:12px;">
          <img v-if="regForm.avatarUrl" :src="regForm.avatarUrl" alt="头像预览" style="width:56px;height:56px;border-radius:50%;object-fit:cover;border:2px solid #fb923c;flex-shrink:0;" />
          <div v-else style="width:56px;height:56px;border-radius:50%;background:#fff4ef;border:2px dashed #fb923c;display:flex;align-items:center;justify-content:center;font-size:22px;flex-shrink:0;">📷</div>
          <div style="flex:1;min-width:0;">
            <label style="margin-bottom:4px;">个人头像（可选，支持相册图片上传）</label>
            <input type="file" accept="image/*" @change="handleRegAvatarUpload" style="font-size:12px;" />
          </div>
        </div>
        <div class="form-row">
          <label>注册身份</label>
          <select class="select" v-model="regForm.role">
            <option value="STUDENT">🎓 学生</option>
            <option value="RIDER">🛵 配送员（勤工助学/专送）</option>
            <option value="MERCHANT">🏪 商家（食堂档口）</option>
          </select>
        </div>
        <div class="form-row">
          <label>所属学校（必选，注册后自动进入本校页面）</label>
          <select class="select" v-model.number="regForm.universityId" @change="onRegUniversityChange">
            <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}（{{ u.city }} · {{ u.district }}）</option>
          </select>
        </div>
        <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <div>
            <label>{{ regForm.role === 'STUDENT' ? '学号（必填）' : '工号 / 学号' }}</label>
            <input class="input" v-model="regForm.studentNo" :placeholder="regForm.role === 'STUDENT' ? '如 2024010888' : '如 R202601'" />
          </div>
          <div>
            <label>真实姓名（必填）</label>
            <input class="input" v-model="regForm.nickname" placeholder="如 王强" />
          </div>
        </div>
        <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
          <div><label>登录用户名（≥3位）</label><input class="input" v-model="regForm.username" placeholder="如 stu2026" /></div>
          <div><label>登录密码（≥4位）</label><input class="input" type="password" v-model="regForm.password" placeholder="设置密码" /></div>
        </div>
        <div class="form-row">
          <label>联系电话（必填，请输入真实11位手机号）</label>
          <input class="input" v-model.trim="regForm.phone" maxlength="11" inputmode="numeric" placeholder="请输入真实11位中国大陆手机号" />
          <div v-if="regForm.phone && !isValidChinesePhone(regForm.phone)" style="color:#dc2626;font-size:12px;margin-top:4px;">请输入真实有效的11位手机号码（不支持空号、全同号或连续测试假号）</div>
        </div>
        <div v-if="regForm.role === 'MERCHANT'">
          <div class="form-row">
            <label>所属食堂（已按所选学校筛选）</label>
            <select class="select" v-model.number="regForm.canteenId">
              <option v-for="c in regCanteens" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
          <div class="form-row">
            <label>商家店名 / 档口名称（如 1F-东北风味小炒）</label>
            <input class="input" v-model="regForm.shopName" placeholder="请输入您的店铺或档口名称" />
          </div>
          <div class="form-row">
            <label>店铺 / 餐口实景图片（可选，将展示在食堂档口页）</label>
            <input type="file" accept="image/*" class="input" @change="handleRegShopImageUpload" />
            <img v-if="regForm.shopImageUrl" :src="regForm.shopImageUrl" alt="店铺图片预览" style="width:100%;max-height:140px;object-fit:cover;border-radius:10px;margin-top:8px;" />
          </div>
        </div>
        <div class="form-row" v-else>
          <label>{{ regForm.role === 'RIDER' ? '负责配送片区' : '宿舍 / 默认收餐地址' }}</label>
          <input class="input" v-model="regForm.dormAddress" :placeholder="regForm.role === 'RIDER' ? '如 东区学生公寓' : '如 A01公寓 402室'" />
        </div>
        <button class="btn accent" style="width:100%;margin-top:6px;padding:10px;" @click="handleRegister">提交注册并进入本校页面</button>
      </div>
    </div>
    <div v-if="toast" class="toast">{{ toast }}</div>
  </div>

  <!-- ==================== 已登录：按角色展示专属工作台 ==================== -->
  <div v-else>
    <header class="topbar">
      <div class="brand">
        <span>🍱 智膳校园</span>
        <span class="brand-badge">{{ currentUser.university_short ? currentUser.university_short + ' · ' : '' }}{{ roleLabel(currentUser.role) }}工作台</span>
      </div>

      <!-- 管理员可切换预览全部 4 种角色视图 -->
      <div v-if="currentUser.role === 'ADMIN'" class="portal-switch">
        <button class="portal-btn" :class="{ active: activeRole === 'ADMIN' }" @click="switchView('ADMIN')">🛡️ 管理后台</button>
        <button class="portal-btn" :class="{ active: activeRole === 'MERCHANT' }" @click="switchView('MERCHANT')">🏪 商家端</button>
        <button class="portal-btn" :class="{ active: activeRole === 'RIDER' }" @click="switchView('RIDER')">🛵 配送员端</button>
        <button class="portal-btn" :class="{ active: activeRole === 'STUDENT' }" @click="switchView('STUDENT')">🎓 学生端</button>
      </div>

      <div class="user-bar">
        <img v-if="currentUser.avatar_url" :src="currentUser.avatar_url" alt="头像" style="width:30px;height:30px;border-radius:50%;object-fit:cover;border:2px solid rgba(255,255,255,0.65);cursor:pointer;" @click="openProfileModal" />
        <span v-else style="width:30px;height:30px;border-radius:50%;background:rgba(255,255,255,0.22);display:inline-flex;align-items:center;justify-content:center;font-weight:800;font-size:13px;cursor:pointer;" @click="openProfileModal">{{ currentUser.nickname ? currentUser.nickname[0] : '我' }}</span>
        <span v-if="currentUser.university_short" class="pill blue">🏫 {{ currentUser.university_short }}</span>
        <span class="pill orange">{{ roleLabel(currentUser.role) }}</span>
        <span style="cursor:pointer;" @click="openProfileModal">{{ currentUser.nickname }}<span v-if="currentUser.student_no" style="opacity:.75;margin-left:4px;">({{ currentUser.student_no }})</span></span>
        <button class="portal-btn" @click="openComplaintsModal">📢 投诉反馈<span v-if="pendingComplaintCount > 0" style="background:#ef4444;color:#fff;border-radius:999px;padding:1px 6px;font-size:11px;margin-left:4px;">{{ pendingComplaintCount }}</span></button>
        <button class="portal-btn" @click="openProfileModal">👤 个人中心</button>
        <button class="portal-btn" @click="handleLogout">退出登录</button>
      </div>
    </header>

    <div class="container">
      <!-- ==================== 1. 学生端 (STUDENT) ==================== -->
      <template v-if="activeRole === 'STUDENT'">
        <div class="subnav">
          <button class="tab-btn" :class="{ active: studentTab === 'order' }" @click="studentTab = 'order'">🏠 校园美食首页</button>
          <button class="tab-btn" :class="{ active: studentTab === 'stalls' }" @click="openStallsTab()">🏪 食堂档口 ({{ webStalls.length }})</button>
          <button class="tab-btn" :class="{ active: studentTab === 'myOrders' }" @click="studentTab = 'myOrders'; loadOrders()">📦 我的外卖配送 ({{ orders.length }})</button>
          <button class="tab-btn" :class="{ active: studentTab === 'reviews' }" @click="studentTab = 'reviews'; loadReviews()">⭐ 食堂点评广场 ({{ reviews.length }})</button>
          <button class="tab-btn" :class="{ active: studentTab === 'ai' }" @click="studentTab = 'ai'">🤖 AI 智能客服</button>
          <button class="tab-btn" :class="{ active: studentTab === 'profile' }" @click="openProfileTab()">👤 个人中心</button>
        </div>

        <!-- ==================== 1A. 校园美食首页（同步小程序端） ==================== -->
        <div v-if="studentTab === 'order'">
          <!-- 🏫 本校专属认证横幅 -->
          <div class="school-hero">
            <div style="display:flex;align-items:center;justify-content:space-between;flex-wrap:wrap;gap:12px;">
              <div>
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                  <span style="font-size:20px;font-weight:800;">🏫 {{ currentUniversityName }}</span>
                  <span class="hero-tag">🔒 本校专属封闭食堂</span>
                  <span class="hero-tag">🛵 校园送餐 · 🍽️ 品质食堂 · 🛍️ 预约自提</span>
                </div>
                <div style="opacity:.9;font-size:13px;margin-top:4px;">
                  欢迎 {{ currentUser.nickname }}
                  <span v-if="currentUser.student_no"> · 学号 {{ currentUser.student_no }}</span>
                  · 仅展示本校已认证食堂档口与校内配送服务
                </div>
              </div>
              <div v-if="currentUser.role === 'ADMIN'" style="display:flex;gap:8px;flex-wrap:wrap;">
                <button
                  v-for="u in universities"
                  :key="u.id"
                  class="hero-switch-btn"
                  :class="{ active: selectedUniversityId === u.id }"
                  @click="selectUniversity(u.id)"
                >
                  {{ u.short_name }}
                </button>
              </div>
            </div>
          </div>

          <!-- 1. 顶部 5 秒自动轮播 + 手动点击切换横幅（点击跳转对应页面） -->
          <div v-if="currentBanner" class="web-banner-wrap" @click="handleBannerClick(currentBanner)">
            <button class="web-banner-arrow left" @click.stop="prevWebBanner">‹</button>
            <div v-if="currentBanner.type === 'notice'" class="web-banner-slide web-banner-notice">
              <div class="web-notice-paper">
                <div style="font-size:22px;font-weight:900;display:flex;align-items:center;gap:8px;">
                  <span>😊</span><span>{{ currentBanner.title }}</span>
                  <span class="pill orange" style="margin-left:auto;">点击查看订单配送 ›</span>
                </div>
                <div style="margin-top:8px;color:#dc4b26;font-weight:600;font-size:14px;">{{ currentBanner.desc }}</div>
              </div>
            </div>
            <div v-else class="web-banner-slide" :style="{ background: currentBanner.bg }">
              <div style="flex:1;">
                <span class="hero-tag">{{ currentBanner.tag }}</span>
                <div style="font-size:24px;font-weight:900;margin-top:10px;">{{ currentBanner.title }}</div>
                <div style="font-size:14px;opacity:.92;margin-top:6px;">{{ currentBanner.desc }}</div>
              </div>
              <img v-if="currentBanner.image" :src="currentBanner.image" alt="推荐菜品" class="web-banner-img" />
            </div>
            <button class="web-banner-arrow right" @click.stop="nextWebBanner">›</button>
          </div>
          <div class="web-banner-dots">
            <span
              v-for="(b, idx) in webBanners"
              :key="b.id"
              class="web-banner-dot"
              :class="{ active: bannerIdx === idx }"
              @click="bannerIdx = idx"
            ></span>
          </div>

          <!-- 2. 校园滚动公告栏 -->
          <div class="web-notice-bar" @click="showToast('📢 ' + currentNotice.detail)">
            <span class="web-notice-badge">公告</span>
            <span style="flex:1;font-size:13px;font-weight:600;color:#334155;">{{ currentNotice.title }}</span>
            <span class="muted">点击查看详情 ›</span>
          </div>

          <!-- 3. 五宫格快捷入口 -->
          <div class="web-quick-nav">
            <div v-for="nav in webQuickNavs" :key="nav.key" class="web-quick-item" @click="handleQuickNav(nav.key)">
              <div class="web-quick-circle" :style="{ background: nav.bg }">{{ nav.icon }}</div>
              <span style="font-size:13px;font-weight:700;color:#334155;">{{ nav.label }}</span>
            </div>
          </div>

          <!-- 4. 限时秒杀专区（实时倒计时） -->
          <div v-if="webFlashDishes.length" class="web-flash-card">
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
              <div style="display:flex;align-items:center;gap:10px;">
                <strong style="font-size:17px;">⚡ 限时秒杀</strong>
                <div style="display:flex;align-items:center;gap:4px;">
                  <span class="web-cd-num">{{ countdown.h }}</span>:<span class="web-cd-num">{{ countdown.m }}</span>:<span class="web-cd-num">{{ countdown.s }}</span>
                </div>
              </div>
              <span class="muted" style="cursor:pointer;color:#e4532c;font-weight:700;" @click="openStallsTab()">查看全部商家档口 ›</span>
            </div>
            <div class="web-flash-grid">
              <div v-for="d in webFlashDishes" :key="d.id" class="web-flash-item" @click="openWebDishDetail(d)">
                <div style="position:relative;">
                  <img :src="d.image_url" alt="秒杀菜品" style="width:100%;height:126px;object-fit:cover;display:block;" />
                  <span style="position:absolute;top:0;right:0;background:#2563eb;color:#fff;font-size:11px;font-weight:800;padding:3px 10px;border-bottom-left-radius:10px;">{{ d.discountLabel }}</span>
                </div>
                <div style="padding:10px;">
                  <div style="font-weight:800;font-size:14px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{{ d.name }}</div>
                  <div class="muted" style="margin-top:2px;">🏪 {{ d.stall_name }} · 销量 {{ d.salesCount }}</div>
                  <div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px;">
                    <div>
                      <span class="dish-price" style="font-size:16px;">¥{{ d.flashPriceStr }}</span>
                      <span class="muted" style="text-decoration:line-through;margin-left:4px;">¥{{ d.origPriceStr }}</span>
                    </div>
                    <button class="btn sm" style="border-radius:999px;padding:4px 10px;" @click.stop="addToCart(d)">+</button>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- 5. 校园美食 · 食堂档口视觉横幅 -->
          <div class="web-stall-banner" @click="openStallsTab()">
            <div>
              <div style="font-size:12px;opacity:.92;letter-spacing:1px;">校园美食 · 实景校园餐口 · 点击进入全部商家档口 ›</div>
              <div style="font-size:22px;font-weight:900;margin-top:4px;letter-spacing:2px;">🏪 食堂档口 · 全部商家</div>
            </div>
            <button class="btn secondary" style="background:rgba(255,255,255,0.22);color:#fff;border:1px solid rgba(255,255,255,0.4);" @click.stop="togglePickupMode">
              {{ orderForm.deliveryType === 'PICKUP' ? '🛍️ 当前：预约自提（免配送费）' : '🛵 当前：校园送餐' }}
            </button>
          </div>

          <!-- 6. 美食推荐网格 + 购物车 -->
          <div class="grid-main">
            <div class="card">
              <div class="card-title">
                <span>🍽️ 美食推荐（点击图片查看详情）</span>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <select class="select" style="width:140px;" v-model="selectedCanteenId" @change="loadDishes">
                    <option :value="0">本校全部食堂</option>
                    <option v-for="c in filteredCanteens" :key="c.id" :value="c.id">{{ c.name }}</option>
                  </select>
                  <select class="select" style="width:105px;" v-model="selectedCategory" @change="loadDishes">
                    <option value="全部">全部分类</option><option value="主食">主食</option><option value="面食">面食</option><option value="轻食">轻食</option><option value="饮品">饮品</option><option value="小吃">小吃</option>
                  </select>
                  <input class="input" style="width:170px;" v-model="keyword" placeholder="搜菜品/商家店名..." @keyup.enter="loadDishes" />
                  <button class="btn secondary sm" @click="loadDishes">搜索</button>
                </div>
              </div>
              <div class="dish-grid">
                <div v-for="d in webDecoratedDishes" :key="d.id" class="dish-card" style="cursor:pointer;" @click="openWebDishDetail(d)">
                  <div>
                    <div style="position:relative;">
                      <img v-if="d.image_url" :src="d.image_url" alt="菜品图" style="width:100%;height:150px;object-fit:cover;border-radius:10px;margin-bottom:8px;display:block;" />
                      <span v-if="d.discountLabel" style="position:absolute;top:0;left:0;background:#2563eb;color:#fff;font-size:11px;font-weight:800;padding:3px 10px;border-top-left-radius:10px;border-bottom-right-radius:10px;">{{ d.discountLabel }}</span>
                    </div>
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                      <strong>{{ d.name }}</strong><span class="pill blue">食堂档口</span>
                    </div>
                    <div class="muted" style="margin-top:4px;">{{ d.description }}</div>
                  </div>
                  <div>
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-top:6px;">
                      <div>
                        <span class="dish-price">¥{{ d.displayPrice }}</span>
                        <span v-if="d.isFlash" class="muted" style="text-decoration:line-through;margin-left:4px;">¥{{ d.origPriceStr }}</span>
                        <span class="muted" style="margin-left:6px;">销量 {{ d.salesCount }}</span>
                      </div>
                      <button class="btn sm" @click.stop="addToCart(d)">+ 加购</button>
                    </div>
                    <!-- 商家店名底栏 -->
                    <div class="web-shop-footer" @click.stop="enterStallByDish(d)">
                      <div class="web-shop-badge" :style="{ background: d.shopColor }">{{ d.shopBadge }}</div>
                      <div style="min-width:0;flex:1;">
                        <div style="font-weight:800;font-size:13px;color:#0f172a;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{{ d.stall_name }}</div>
                        <div class="muted" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{{ d.canteen_name }} · 进店 ›</div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="card">
              <div class="card-title">
                <span>🛒 购物车 & 配送下单</span>
                <button v-if="cart.length" class="btn secondary sm" @click="cart = []">清空</button>
              </div>
              <div v-if="!cart.length" class="muted" style="padding:20px 0;text-align:center;">请先选择想吃的食堂菜品或进入「食堂档口」点餐</div>
              <div v-else>
                <div v-for="item in cart" :key="item.dishId" style="display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid #f1f5f9;">
                  <div><div style="font-weight:600;font-size:13px;">{{ item.name }}</div><div class="muted">¥{{ item.price }} × {{ item.quantity }}</div></div>
                  <div style="display:flex;gap:6px;align-items:center;">
                    <button class="btn secondary sm" @click="changeQty(item, -1)">-</button><span>{{ item.quantity }}</span><button class="btn secondary sm" @click="changeQty(item, 1)">+</button>
                  </div>
                </div>
                <div style="margin-top:12px;">
                  <div class="form-row"><label>配送方式</label>
                    <select class="select" v-model="orderForm.deliveryType">
                      <option value="DELIVERY">校园外卖配送（直达宿舍/教学楼）</option>
                      <option value="PICKUP">食堂窗口到店自取（免配送费）</option>
                    </select>
                  </div>
                  <div class="form-row"><label>收餐地址</label><input class="input" v-model="orderForm.deliveryAddress" /></div>
                  <div class="form-row"><label>联系人 & 电话</label>
                    <div style="display:flex;gap:6px;"><input class="input" v-model="orderForm.studentName" /><input class="input" v-model="orderForm.studentPhone" /></div>
                  </div>
                  <div class="form-row"><label>口味备注</label><input class="input" v-model="orderForm.remark" placeholder="如：少辣、放楼下外卖柜" /></div>
                  <div style="display:flex;justify-content:space-between;margin:12px 0;font-weight:700;">
                    <span>预计合计（{{ orderForm.deliveryType === 'PICKUP' ? '自提免配送费' : '含配送费' }}）</span><span class="dish-price">¥{{ cartTotal.toFixed(2) }}</span>
                  </div>
                  <button class="btn" style="width:100%;" @click="submitOrder">提交校园外卖订单</button>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- ==================== 1B. 食堂档口（全部商家档口 + 进店点餐） ==================== -->
        <div v-if="studentTab === 'stalls'">
          <!-- A. 全部商家档口列表 -->
          <div v-if="!activeStall">
            <div class="card" style="margin-bottom:16px;">
              <div class="card-title">
                <span>🏪 {{ currentUniversityName }} · 全部商家档口 ({{ filteredWebStalls.length }})</span>
                <div style="display:flex;gap:8px;flex-wrap:wrap;">
                  <input class="input" style="width:220px;" v-model="stallKeyword" placeholder="搜索商家店名、菜品或食堂..." />
                  <select class="select" style="width:140px;" v-model.number="stallCanteenFilter">
                    <option :value="0">全部食堂</option>
                    <option v-for="c in filteredCanteens" :key="c.id" :value="c.id">{{ c.name }}</option>
                  </select>
                  <select class="select" style="width:120px;" v-model="stallSortBy">
                    <option value="default">综合排序</option>
                    <option value="sales">销量最高</option>
                    <option value="speed">配送最快</option>
                    <option value="fee">低配送费</option>
                  </select>
                </div>
              </div>

              <div class="web-stall-grid">
                <div v-for="s in filteredWebStalls" :key="s.key" class="web-stall-card" style="padding:16px;" @click="enterWebStall(s)">
                  <div style="display:flex;gap:16px;align-items:flex-start;">
                    <img :src="s.stallImageUrl" alt="商家招牌" style="width:118px;height:118px;object-fit:cover;border-radius:14px;flex-shrink:0;border:1px solid #f1f5f9;box-shadow:0 4px 12px rgba(15,23,42,0.08);" />
                    <div style="flex:1;min-width:0;">
                      <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;">
                        <strong style="font-size:17px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{{ s.stallName }}</strong>
                        <span style="background:#52c45a;color:#fff;font-size:11px;font-weight:700;padding:2px 10px;border-radius:6px;flex-shrink:0;">营业中</span>
                      </div>
                      <div style="display:flex;justify-content:space-between;align-items:center;margin-top:6px;">
                        <span style="color:#e4532c;font-weight:700;font-size:13px;">销量 {{ s.totalSales }}</span>
                        <span class="muted">≤{{ s.avg_delivery_min }}分钟</span>
                      </div>
                      <div class="muted" style="margin-top:4px;color:#334155;">{{ s.canteenName }} · 配送费 ¥{{ s.delivery_fee }}</div>
                      <div style="margin-top:8px;padding:7px 10px;background:#fff3ea;border-radius:8px;font-size:12px;color:#c2410c;">
                        现点现做品质保障，用餐高峰期骑手送餐较忙请同学们耐心等待~
                      </div>
                      <div style="display:flex;gap:8px;margin-top:10px;overflow-x:auto;">
                        <div v-for="d in s.previewDishes" :key="d.id" style="width:86px;flex-shrink:0;" @click.stop="openWebDishDetail(d)">
                          <img :src="d.image_url" alt="招牌菜" style="width:86px;height:62px;object-fit:cover;border-radius:8px;display:block;" />
                          <div style="font-size:11px;font-weight:700;margin-top:4px;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">{{ d.name }}</div>
                          <div style="font-size:12px;font-weight:800;color:#e4532c;">¥{{ d.price }}</div>
                        </div>
                      </div>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </div>

          <!-- B. 商家档口专属点餐页 -->
          <div v-else>
            <div class="school-hero" style="padding:18px 22px;">
              <div style="display:flex;align-items:center;gap:18px;flex-wrap:wrap;">
                <img :src="activeStall.stallImageUrl" alt="商家招牌" style="width:116px;height:116px;object-fit:cover;border-radius:14px;border:3px solid rgba(255,255,255,0.65);" />
                <div style="flex:1;min-width:220px;">
                  <div style="display:flex;align-items:center;gap:10px;flex-wrap:wrap;">
                    <button class="hero-switch-btn" @click="activeStall = null">← 返回全部档口</button>
                    <span class="hero-tag">📍 {{ activeStall.canteenName }}</span>
                  </div>
                  <div style="font-size:24px;font-weight:900;margin-top:8px;">🏪 {{ activeStall.stallName }}</div>
                  <div style="font-size:13px;opacity:.92;margin-top:6px;">
                    ⭐ {{ activeStall.rating }}分 · 月售 {{ activeStall.totalSales }} · ⏱️ 约 {{ activeStall.avg_delivery_min }} 分钟送达 · 配送费 ¥{{ activeStall.delivery_fee }}
                  </div>
                </div>
              </div>
            </div>

            <div class="grid-main">
              <div class="card">
                <div class="card-title">
                  <span>🍲 本档口在售菜品（{{ activeStallDishes.length }}）</span>
                  <div style="display:flex;gap:8px;flex-wrap:wrap;">
                    <button
                      v-for="cat in activeStallCategories"
                      :key="cat"
                      class="btn sm"
                      :class="activeStallCategory === cat ? '' : 'secondary'"
                      @click="activeStallCategory = cat"
                    >{{ cat }}</button>
                  </div>
                </div>
                <div class="dish-grid">
                  <div v-for="d in activeStallDishes" :key="d.id" class="dish-card" style="cursor:pointer;" @click="openWebDishDetail(d)">
                    <div>
                      <img v-if="d.image_url" :src="d.image_url" alt="菜品图" style="width:100%;height:148px;object-fit:cover;border-radius:10px;margin-bottom:8px;display:block;" />
                      <div style="display:flex;justify-content:space-between;align-items:center;">
                        <strong>{{ d.name }}</strong><span class="pill">{{ d.category }}</span>
                      </div>
                      <div class="muted" style="margin-top:4px;">{{ d.description }}</div>
                    </div>
                    <div style="display:flex;justify-content:space-between;align-items:center;margin-top:8px;">
                      <div><span class="dish-price">¥{{ d.price }}</span><span class="muted" style="margin-left:6px;">月销 {{ d.monthly_sales }}</span></div>
                      <button class="btn sm" @click.stop="addToCart(d)">+ 加入购物车</button>
                    </div>
                  </div>
                </div>
              </div>

              <div class="card">
                <div class="card-title">
                  <span>🛒 档口点餐购物车</span>
                  <button v-if="cart.length" class="btn secondary sm" @click="cart = []">清空</button>
                </div>
                <div v-if="!cart.length" class="muted" style="padding:20px 0;text-align:center;">点击左侧菜品「+ 加入购物车」即可下单</div>
                <div v-else>
                  <div v-for="item in cart" :key="item.dishId" style="display:flex;justify-content:space-between;align-items:center;padding:8px 0;border-bottom:1px solid #f1f5f9;">
                    <div><div style="font-weight:600;font-size:13px;">{{ item.name }}</div><div class="muted">¥{{ item.price }} × {{ item.quantity }}</div></div>
                    <div style="display:flex;gap:6px;align-items:center;">
                      <button class="btn secondary sm" @click="changeQty(item, -1)">-</button><span>{{ item.quantity }}</span><button class="btn secondary sm" @click="changeQty(item, 1)">+</button>
                    </div>
                  </div>
                  <div style="margin-top:12px;">
                    <div class="form-row"><label>配送方式</label>
                      <select class="select" v-model="orderForm.deliveryType">
                        <option value="DELIVERY">校园外卖配送（直达宿舍/教学楼）</option>
                        <option value="PICKUP">食堂窗口到店自取（免配送费）</option>
                      </select>
                    </div>
                    <div class="form-row"><label>收餐地址</label><input class="input" v-model="orderForm.deliveryAddress" /></div>
                    <div class="form-row"><label>口味备注</label><input class="input" v-model="orderForm.remark" placeholder="如：少辣、放楼下外卖柜" /></div>
                    <div style="display:flex;justify-content:space-between;margin:12px 0;font-weight:700;">
                      <span>预计合计</span><span class="dish-price">¥{{ cartTotal.toFixed(2) }}</span>
                    </div>
                    <button class="btn" style="width:100%;" @click="submitOrder">提交校园外卖订单</button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <div v-if="studentTab === 'myOrders'" class="card">
          <div class="card-title"><span>📦 我的外卖订单与实时配送</span><button class="btn secondary sm" @click="loadOrders">刷新</button></div>
          <div v-for="o in orders" :key="o.id" style="border:1px solid var(--border);border-radius:10px;padding:14px;margin-bottom:12px;">
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <div><strong>{{ o.canteen_name }}</strong><span class="muted" style="margin-left:10px;">单号：{{ o.order_no }}</span></div>
              <span class="pill" :class="statusColor(o.status)">{{ statusLabel(o.status) }}</span>
            </div>
            <div class="muted" style="margin:6px 0;">
              📍 {{ o.delivery_type === 'PICKUP' ? '到店自取' : '配送至：' + o.delivery_address }}
              <span v-if="o.rider_name" style="margin-left:12px;">🛵 骑手：{{ o.rider_name }} ({{ o.rider_phone }})</span>
            </div>
            <div style="font-size:13px;margin:6px 0;">
              菜品：<span v-for="(it, idx) in (o.items || [])" :key="it.id">{{ it.dish_name }} ×{{ it.quantity }}<span v-if="idx < o.items.length - 1">、</span></span>
            </div>
            <div style="display:flex;gap:14px;flex-wrap:wrap;margin:8px 0;font-size:12px;">
              <span class="pill blue" v-if="o.estimated_delivery_str">⏱️ 预计送达：{{ o.estimated_delivery_str }}</span>
              <span class="pill green" v-if="o.delivered_time_str">✅ 实际送达：{{ o.delivered_time_str }}</span>
            </div>
            <div style="display:flex;justify-content:space-between;margin-top:8px;">
              <strong style="color:var(--primary);">实付 ¥{{ o.total_amount }}</strong>
              <span class="muted">备注：{{ o.remark || '无' }} · 下单：{{ o.created_time_str || o.created_at }}</span>
            </div>
          </div>
        </div>

        <div v-if="studentTab === 'reviews'" class="grid-main">
          <div class="card">
            <div class="card-title">⭐ 学生真实点评（本人评论支持修改与删除）</div>
            <div v-for="r in reviews" :key="r.id" style="border-bottom:1px solid var(--border);padding:14px 0;">
              <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
                <div><strong>{{ r.user_nickname }}</strong><span class="pill" style="margin-left:8px;">{{ r.canteen_name }}</span><span v-if="r.dish_name" class="pill blue" style="margin-left:6px;">{{ r.dish_name }}</span></div>
                <div style="display:flex;align-items:center;gap:8px;">
                  <span class="pill orange">{{ '★'.repeat(r.rating) }}{{ '☆'.repeat(5 - r.rating) }} {{ r.rating }}.0</span>
                  <template v-if="canManageReview(r)">
                    <button class="btn secondary sm" @click="startEditReview(r)">✏️ 修改</button>
                    <button class="btn danger sm" @click="removeReview(r.id)">🗑️ 删除</button>
                  </template>
                </div>
              </div>
              <div v-if="editingReviewId === r.id" style="margin-top:12px;padding:12px;background:#fff7ed;border:1px solid #fed7aa;border-radius:12px;">
                <div style="display:flex;gap:16px;flex-wrap:wrap;margin-bottom:10px;font-size:13px;">
                  <div><span class="muted">综合：</span><span v-for="s in 5" :key="'er-'+s" style="cursor:pointer;font-size:20px;" :style="{ color: s <= editReviewForm.rating ? '#f59e0b' : '#cbd5e1' }" @click="editReviewForm.rating = s">★</span></div>
                  <div><span class="muted">口味：</span><span v-for="s in 5" :key="'et-'+s" style="cursor:pointer;font-size:20px;" :style="{ color: s <= editReviewForm.tasteScore ? '#f59e0b' : '#cbd5e1' }" @click="editReviewForm.tasteScore = s">★</span></div>
                  <div><span class="muted">配送：</span><span v-for="s in 5" :key="'ed-'+s" style="cursor:pointer;font-size:20px;" :style="{ color: s <= editReviewForm.deliveryScore ? '#f59e0b' : '#cbd5e1' }" @click="editReviewForm.deliveryScore = s">★</span></div>
                </div>
                <textarea class="textarea" rows="3" v-model="editReviewForm.content" placeholder="修改您的点评内容..."></textarea>
                <div style="display:flex;gap:8px;margin-top:8px;justify-content:flex-end;">
                  <button class="btn secondary sm" @click="editingReviewId = null">取消</button>
                  <button class="btn accent sm" @click="saveEditReview(r.id)">保存修改</button>
                </div>
              </div>
              <template v-else>
                <p style="margin:8px 0;font-size:14px;">{{ r.content }}</p>
                <img v-if="r.image_url" :src="r.image_url" alt="晒图" style="max-width:180px;border-radius:8px;margin-bottom:8px;" />
                <div class="muted">口味 {{ r.taste_score }} 星 · 配送 {{ r.delivery_score }} 星 · {{ r.created_at }}</div>
              </template>
              <div v-if="r.reply" style="margin-top:8px;padding:8px 12px;background:#f8fafc;border-left:3px solid var(--accent);font-size:12px;"><strong>商家回复：</strong>{{ r.reply }}</div>
            </div>
          </div>
          <div class="card">
            <div class="card-title">✍️ 发布食堂点评</div>
            <div class="form-row"><label>选择食堂</label><select class="select" v-model="reviewForm.canteenId"><option v-for="c in canteens" :key="c.id" :value="c.id">{{ c.name }}</option></select></div>
            <div class="form-row"><label>点评菜品</label><select class="select" v-model="reviewForm.dishId"><option value="">整体就餐体验</option><option v-for="d in allDishes" :key="d.id" :value="d.id">{{ d.name }}</option></select></div>
            <div class="form-row">
              <label>综合评分（点击 1~5 星）：<strong style="color:#f59e0b;">{{ reviewForm.rating }} 星</strong></label>
              <div style="display:flex;gap:6px;align-items:center;">
                <span v-for="s in 5" :key="'r-'+s" style="cursor:pointer;font-size:26px;line-height:1;" :style="{ color: s <= reviewForm.rating ? '#f59e0b' : '#cbd5e1' }" @click="reviewForm.rating = s">★</span>
                <span class="muted" style="margin-left:6px;">{{ ['', '很差', '一般', '不错', '推荐', '超赞'][reviewForm.rating] }}</span>
              </div>
            </div>
            <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
              <div>
                <label>口味（{{ reviewForm.tasteScore }} 星）</label>
                <div><span v-for="s in 5" :key="'t-'+s" style="cursor:pointer;font-size:22px;" :style="{ color: s <= reviewForm.tasteScore ? '#f59e0b' : '#cbd5e1' }" @click="reviewForm.tasteScore = s">★</span></div>
              </div>
              <div>
                <label>配送（{{ reviewForm.deliveryScore }} 星）</label>
                <div><span v-for="s in 5" :key="'d-'+s" style="cursor:pointer;font-size:22px;" :style="{ color: s <= reviewForm.deliveryScore ? '#f59e0b' : '#cbd5e1' }" @click="reviewForm.deliveryScore = s">★</span></div>
              </div>
            </div>
            <div class="form-row"><label>晒图上传（OSS）</label><input type="file" accept="image/*" @change="handleUpload" /></div>
            <div class="form-row"><label>点评内容</label><textarea class="textarea" rows="4" v-model="reviewForm.content" placeholder="分享菜品口味或配送体验..."></textarea></div>
            <button class="btn" style="width:100%;" @click="submitReview">发布点评</button>
          </div>
        </div>

        <div v-if="studentTab === 'ai'" class="card">
          <div class="card-title">
            <span>🤖 校园用餐 AI 智能客服</span>
            <span class="pill green">百度千帆 ERNIE-5.1 已在线</span>
          </div>
          <div style="display:flex;gap:8px;flex-wrap:wrap;margin-bottom:12px;">
            <button
              v-for="q in ['📦 查一下我的最新订单和预计送达时间', '🔥 推荐本校销量最高、最实惠的招牌菜', '⏱️ 餐柜打不开或配送超时怎么办？', '🛍️ 怎么使用预约自提免配送费？']"
              :key="q"
              class="btn secondary sm"
              :disabled="chatLoading"
              @click="chatInput = q; sendChat()"
            >{{ q }}</button>
          </div>
          <div class="chat-box">
            <div v-for="(m, idx) in chatMessages" :key="idx" class="chat-msg" :class="m.role"><div class="chat-bubble">{{ m.text }}</div></div>
            <div v-if="chatLoading" class="chat-msg bot"><div class="chat-bubble muted">✨ 百度千帆 AI 正在结合本校食堂与订单数据思考中...</div></div>
          </div>
          <div style="display:flex;gap:8px;">
            <input class="input" v-model="chatInput" placeholder="问我：查我的最新订单 / 推荐本校好吃的 / 配送超时怎么办..." @keyup.enter="sendChat" />
            <button class="btn accent" @click="sendChat" :disabled="chatLoading">{{ chatLoading ? '思考中...' : '发送' }}</button>
          </div>
        </div>

        <div v-if="studentTab === 'profile'" class="card" style="max-width:680px;margin:0 auto;">
          <div class="card-title">
            <span>👤 个人中心 · 我的信息</span>
            <span class="pill orange">{{ roleLabel(currentUser.role) }} · {{ currentUser.username }}</span>
          </div>
          <div class="form-row">
            <label>所属学校</label>
            <select class="select" v-model.number="profileForm.universityId">
              <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}（{{ u.city }}）</option>
            </select>
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
            <div class="form-row"><label>学号 / 工号</label><input class="input" v-model="profileForm.studentNo" placeholder="请输入学号或工号" /></div>
            <div class="form-row"><label>真实姓名</label><input class="input" v-model="profileForm.nickname" placeholder="请输入真实姓名" /></div>
          </div>
          <div style="display:grid;grid-template-columns:1fr 1fr;gap:12px;">
            <div class="form-row"><label>联系电话</label><input class="input" v-model="profileForm.phone" placeholder="请输入联系电话" /></div>
            <div class="form-row"><label>修改密码（留空则不变，≥4位）</label><input class="input" type="password" v-model="profileForm.newPassword" placeholder="输入新密码..." /></div>
          </div>
          <div class="form-row"><label>默认收餐地址 / 宿舍</label><input class="input" v-model="profileForm.dormAddress" placeholder="如：A01学生公寓 402室" /></div>
          <div style="display:flex;gap:10px;margin-top:14px;">
            <button class="btn" style="flex:1;" @click="saveWebProfile">💾 保存个人信息</button>
            <button class="btn danger" @click="handleLogout">🔄 切换账号 / 退出登录</button>
          </div>
        </div>
      </template>

      <!-- ==================== 2. 配送员端 (RIDER) ==================== -->
      <template v-else-if="activeRole === 'RIDER'">
        <div class="stats-grid">
          <div class="stat-box"><div class="muted">待抢单 / 待取餐</div><div class="stat-val" style="color:var(--primary);">{{ riderPoolOrders.length }}</div></div>
          <div class="stat-box"><div class="muted">配送中订单</div><div class="stat-val">{{ riderActiveOrders.length }}</div></div>
          <div class="stat-box"><div class="muted">已完成订单</div><div class="stat-val" style="color:var(--success);">{{ riderDoneOrders.length }}</div></div>
          <div class="stat-box"><div class="muted">负责片区</div><div class="stat-val" style="font-size:16px;">{{ currentUser.dorm_address || '校园全区' }}</div></div>
        </div>

        <div class="card">
          <div class="card-title"><span>🛵 待抢单 / 待取餐大厅</span><button class="btn secondary sm" @click="loadOrders">刷新任务</button></div>
          <div v-if="!riderPoolOrders.length" class="muted">暂无待取餐外卖订单</div>
          <div v-for="o in riderPoolOrders" :key="o.id" style="border:1px solid var(--border);border-radius:10px;padding:14px;margin-bottom:10px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
            <div>
              <strong>{{ o.canteen_name }} → {{ o.delivery_address }}</strong>
              <span class="pill orange" style="margin-left:8px;">{{ statusLabel(o.status) }}</span>
              <span v-if="o.estimated_delivery_str" class="pill blue" style="margin-left:6px;">⏱️ 预计 {{ o.estimated_delivery_str }} 送达</span>
              <div class="muted" style="margin-top:4px;">单号：{{ o.order_no }} · 顾客：{{ o.student_name }} ({{ o.student_phone }}) · 配送费 ¥{{ o.delivery_fee }}</div>
            </div>
            <button class="btn" @click="riderAccept(o.id)">抢单并开始配送</button>
          </div>
        </div>

        <div class="card">
          <div class="card-title"><span>📦 我的配送中任务</span></div>
          <div v-if="!riderActiveOrders.length" class="muted">当前没有配送中的订单</div>
          <div v-for="o in riderActiveOrders" :key="o.id" style="border:1px solid var(--border);border-radius:10px;padding:14px;margin-bottom:10px;display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
            <div>
              <strong>{{ o.canteen_name }} → {{ o.delivery_address }}</strong>
              <span class="pill blue" style="margin-left:8px;">配送中</span>
              <span v-if="o.estimated_delivery_str" class="pill orange" style="margin-left:6px;">⏱️ 要求 {{ o.estimated_delivery_str }} 前送达</span>
              <div class="muted" style="margin-top:4px;">单号：{{ o.order_no }} · 顾客：{{ o.student_name }} ({{ o.student_phone }}) · 备注：{{ o.remark || '无' }}</div>
            </div>
            <button class="btn accent" @click="setStatus(o.id, 'COMPLETED')">✅ 确认已送达</button>
          </div>
        </div>
      </template>

      <!-- ==================== 3. 商家端 (MERCHANT) ==================== -->
      <template v-else-if="activeRole === 'MERCHANT'">
        <div class="subnav">
          <button class="tab-btn" :class="{ active: merchantTab === 'orders' }" @click="merchantTab = 'orders'">🧾 本店实时订单 ({{ merchantOrders.length }})</button>
          <button class="tab-btn" :class="{ active: merchantTab === 'dishes' }" @click="merchantTab = 'dishes'">🍲 本店菜品管理 ({{ merchantDishes.length }})</button>
          <button class="tab-btn" :class="{ active: merchantTab === 'reviews' }" @click="merchantTab = 'reviews'">💬 顾客点评回复 ({{ merchantReviews.length }})</button>
        </div>

        <div v-if="merchantTab === 'orders'" class="card">
          <div class="card-title"><span>🏪 商家接单与出餐管理</span><button class="btn secondary sm" @click="loadOrders">刷新订单</button></div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>单号</th><th>顾客与地址</th><th>菜品明细</th><th>金额</th><th>送达时间</th><th>状态</th><th>商家操作</th></tr></thead>
              <tbody>
                <tr v-for="o in merchantOrders" :key="o.id">
                  <td>{{ o.order_no }}</td>
                  <td>{{ o.student_name }}<div class="muted">{{ o.delivery_address }}</div></td>
                  <td><span v-for="(it, i) in (o.items || [])" :key="it.id">{{ it.dish_name }}×{{ it.quantity }}<span v-if="i < o.items.length - 1">、</span></span></td>
                  <td><strong>¥{{ o.total_amount }}</strong></td>
                  <td>
                    <div class="muted" v-if="o.estimated_delivery_str">预计：{{ o.estimated_delivery_str }}</div>
                    <div style="color:var(--success);font-size:12px;font-weight:600;" v-if="o.delivered_time_str">送达：{{ o.delivered_time_str }}</div>
                  </td>
                  <td><span class="pill" :class="statusColor(o.status)">{{ statusLabel(o.status) }}</span></td>
                  <td>
                    <button v-if="o.status === 'PENDING'" class="btn sm" @click="setStatus(o.id, 'PREPARING')">接单制作</button>
                    <span v-else class="muted">{{ o.rider_name ? '骑手：' + o.rider_name : '等待骑手取餐' }}</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <div v-if="merchantTab === 'dishes'" class="grid-main">
          <div class="card">
            <div class="card-title">本店在售菜品</div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>菜品</th><th>档口</th><th>分类</th><th>价格</th><th>月销</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="d in merchantDishes" :key="d.id">
                    <td>
                      <div style="display:flex;align-items:center;gap:8px;">
                        <img v-if="d.image_url" :src="d.image_url" alt="菜品" style="width:44px;height:44px;object-fit:cover;border-radius:8px;" />
                        <strong>{{ d.name }}</strong>
                      </div>
                    </td><td>{{ d.stall_name }}</td><td><span class="pill">{{ d.category }}</span></td><td>¥{{ d.price }}</td><td>{{ d.monthly_sales }}</td>
                    <td><button class="btn danger sm" @click="removeDish(d.id)">下架</button></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
          <div class="card">
            <div class="card-title">上架新菜品</div>
            <div class="form-row">
              <label>所属食堂（可下拉选择或直接编写新食堂）</label>
              <input class="input" list="merchant-canteen-presets" v-model.trim="dishForm.canteenName" placeholder="选择已有食堂或手动输入食堂名称" />
              <datalist id="merchant-canteen-presets">
                <option v-for="c in canteens" :key="c.id" :value="c.name"></option>
              </datalist>
            </div>
            <div class="form-row"><label>档口名称</label><input class="input" v-model="dishForm.stallName" /></div>
            <div class="form-row"><label>菜品名称</label><input class="input" v-model="dishForm.name" /></div>
            <div class="form-row">
              <label>分类（可下拉选择或自行编写）</label>
              <input class="input" list="dish-category-presets" v-model.trim="dishForm.category" maxlength="20" placeholder="如 主食、面食、东北铁锅、麻辣香锅" />
              <datalist id="dish-category-presets">
                <option value="主食"></option><option value="面食"></option><option value="轻食"></option><option value="饮品"></option><option value="小吃"></option><option value="盖浇饭"></option><option value="烧腊"></option><option value="麻辣烫"></option>
              </datalist>
            </div>
            <div class="form-row"><label>价格 (元)</label><input class="input" type="number" step="0.5" v-model="dishForm.price" /></div>
            <div class="form-row">
              <label>菜品图片（可选，支持本地上传）</label>
              <input type="file" accept="image/*" @change="handleDishImageUpload" />
              <img v-if="dishForm.imageUrl" :src="dishForm.imageUrl" alt="预览" style="width:100%;max-height:140px;object-fit:cover;border-radius:10px;margin-top:8px;" />
            </div>
            <div class="form-row"><label>简介</label><textarea class="textarea" rows="2" v-model="dishForm.description"></textarea></div>
            <button class="btn" style="width:100%;" @click="addDish">上架到本店</button>
          </div>
        </div>

        <div v-if="merchantTab === 'reviews'" class="card">
          <div class="card-title">本店顾客点评回复</div>
          <div v-for="r in merchantReviews" :key="r.id" style="border-bottom:1px solid var(--border);padding:12px 0;">
            <div style="display:flex;justify-content:space-between;"><strong>{{ r.user_nickname }} · {{ r.dish_name }}</strong><span class="pill orange">{{ r.rating }} 星</span></div>
            <p style="margin:6px 0;font-size:13px;">{{ r.content }}</p>
            <div style="display:flex;gap:8px;margin-top:6px;">
              <input class="input" v-model="replyInputs[r.id]" :placeholder="r.reply || '输入商家官方回复...'" />
              <button class="btn sm accent" @click="sendReply(r.id)">保存回复</button>
            </div>
          </div>
        </div>
      </template>

      <!-- ==================== 4. 管理员端 (ADMIN) ==================== -->
      <template v-else>
        <div class="stats-grid" v-if="stats">
          <div class="stat-box"><div class="muted">全平台用户</div><div class="stat-val" style="color:#7c3aed;">{{ stats.totalUsers ?? adminUsers.length }}</div></div>
          <div class="stat-box"><div class="muted">已接入高校</div><div class="stat-val" style="color:var(--accent);">{{ stats.totalUniversities }}</div></div>
          <div class="stat-box"><div class="muted">已接入食堂</div><div class="stat-val">{{ stats.totalCanteens }}</div></div>
          <div class="stat-box"><div class="muted">累计外卖订单</div><div class="stat-val">{{ stats.totalOrders }}</div></div>
          <div class="stat-box"><div class="muted">进行中配送单</div><div class="stat-val" style="color:var(--primary);">{{ stats.deliveringOrders }}</div></div>
          <div class="stat-box"><div class="muted">平台总营业额</div><div class="stat-val">¥{{ stats.totalRevenue }}</div></div>
          <div class="stat-box"><div class="muted">综合口碑评分</div><div class="stat-val">⭐ {{ stats.avgRating }}</div></div>
        </div>

        <div class="subnav">
          <button class="tab-btn" :class="{ active: adminTab === 'analytics' }" @click="openAdminAnalytics">📊 数据分析</button>
          <button class="tab-btn" :class="{ active: adminTab === 'users' }" @click="adminTab = 'users'; loadAdminUsers()">👥 全平台用户管理</button>
          <button class="tab-btn" :class="{ active: adminTab === 'schools' }" @click="adminTab = 'schools'">🏫 高校与食堂接入</button>
          <button class="tab-btn" :class="{ active: adminTab === 'orders' }" @click="adminTab = 'orders'">🛵 全局订单调度</button>
          <button class="tab-btn" :class="{ active: adminTab === 'dishes' }" @click="adminTab = 'dishes'">🍲 全平台菜品管理</button>
          <button class="tab-btn" :class="{ active: adminTab === 'reviews' }" @click="adminTab = 'reviews'">💬 点评审核回复</button>
          <button class="tab-btn" :class="{ active: adminTab === 'aiReport' }" @click="adminTab = 'aiReport'; loadReports()">🧠 百度千帆 AI 报告</button>
          <button class="tab-btn" :class="{ active: adminTab === 'infra' }" @click="adminTab = 'infra'; loadHealth()">🖥️ 三节点集群巡检</button>
        </div>

        <!-- 数据分析工作台（对标多维可视化大屏：分析条件 + 双轴柱折图 + 食堂对比柱图 + 分类环形图 + 自动结论） -->
        <div v-if="adminTab === 'analytics'" style="background:#f2faf7;border-radius:18px;padding:18px;border:1px solid #d1fae5;margin-bottom:18px;">
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;margin-bottom:16px;">
            <div style="display:flex;align-items:center;gap:10px;">
              <span style="display:inline-flex;align-items:center;justify-content:center;width:32px;height:32px;border-radius:8px;background:#00a86b;color:#fff;font-size:17px;font-weight:900;">📊</span>
              <span style="font-size:22px;font-weight:900;color:#065f46;">数据分析</span>
            </div>
            <span class="muted" style="font-size:13px;">基于 campus_dining 实时业务数据执行多维分析，筛选条件真实生效</span>
          </div>

          <!-- 第一行：左侧分析条件 + 右侧双轴分析结果图 -->
          <div style="display:grid;grid-template-columns:340px 1fr;gap:16px;margin-bottom:16px;">
            <div class="card" style="margin:0;border-radius:14px;box-shadow:0 4px 16px rgba(6,95,70,.06);">
              <div style="font-size:16px;font-weight:800;color:#0f172a;padding-bottom:12px;border-bottom:1px solid #f1f5f9;margin-bottom:14px;">分析条件</div>

              <div class="form-row">
                <label style="font-size:13px;color:#475569;">分析类型</label>
                <select class="select" v-model="analyticsFilter.analysisType">
                  <option value="price">菜品价格分析（价格区间分布）</option>
                  <option value="orders">订单消费分析（金额区间分布）</option>
                  <option value="rating">口碑评分分析（1-5星分布）</option>
                  <option value="delivery">配送履约分析（订单状态分布）</option>
                </select>
              </div>

              <div class="form-row">
                <label style="font-size:13px;color:#475569;">高校</label>
                <select class="select" v-model="analyticsFilter.universityId" @change="analyticsFilter.canteenId = 0">
                  <option :value="0">全部高校</option>
                  <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}</option>
                </select>
              </div>

              <div class="form-row">
                <label style="font-size:13px;color:#475569;">食堂</label>
                <select class="select" v-model="analyticsFilter.canteenId">
                  <option :value="0">全部食堂</option>
                  <option v-for="c in analyticsCanteenOptions" :key="c.id" :value="c.id">{{ c.name }}</option>
                </select>
              </div>

              <div class="form-row">
                <label style="font-size:13px;color:#475569;">时间范围（按业务时间）</label>
                <select class="select" v-model="analyticsFilter.timeRange">
                  <option value="all">全部时间</option>
                  <option value="week">近一周</option>
                  <option value="month">近一月</option>
                  <option value="quarter">近三月</option>
                </select>
              </div>

              <button
                class="btn"
                :disabled="analyticsLoading"
                @click="runAdminAnalytics"
                style="width:100%;margin-top:8px;background:linear-gradient(135deg,#00a86b,#059669);border:none;font-size:15px;font-weight:800;padding:11px 0;"
              >
                {{ analyticsLoading ? '分析计算中...' : '▶ 开始分析' }}
              </button>
            </div>

            <div class="card" style="margin:0;border-radius:14px;box-shadow:0 4px 16px rgba(6,95,70,.06);display:flex;flex-direction:column;">
              <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:10px;border-bottom:1px solid #f1f5f9;margin-bottom:8px;">
                <span style="font-size:16px;font-weight:800;color:#0f172a;">分析结果 · {{ analyticsData?.mainTitle || '菜品价格区间分布' }}</span>
                <span class="pill green" v-if="analyticsData">样本数：{{ analyticsData.totalCount }}</span>
              </div>
              <div ref="mainChartRef" style="width:100%;height:310px;"></div>
            </div>
          </div>

          <!-- 第二行：左侧食堂均价对比柱图 + 右侧菜品分类分布环形图 -->
          <div style="display:grid;grid-template-columns:1.25fr 1fr;gap:16px;margin-bottom:16px;">
            <div class="card" style="margin:0;border-radius:14px;box-shadow:0 4px 16px rgba(6,95,70,.06);">
              <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:10px;border-bottom:1px solid #f1f5f9;margin-bottom:8px;">
                <span style="font-size:16px;font-weight:800;color:#0f172a;">食堂菜品均价对比</span>
                <span class="muted" style="font-size:12px;">单位：元 / 份（悬停查看营收与订单数）</span>
              </div>
              <div ref="compareChartRef" style="width:100%;height:280px;"></div>
            </div>

            <div class="card" style="margin:0;border-radius:14px;box-shadow:0 4px 16px rgba(6,95,70,.06);">
              <div style="display:flex;justify-content:space-between;align-items:center;padding-bottom:10px;border-bottom:1px solid #f1f5f9;margin-bottom:8px;">
                <span style="font-size:16px;font-weight:800;color:#0f172a;">菜品分类分布</span>
                <span class="muted" style="font-size:12px;">在售菜品结构占比</span>
              </div>
              <div ref="donutChartRef" style="width:100%;height:280px;"></div>
            </div>
          </div>

          <!-- 第三行：自动生成的分析结论 -->
          <div class="card" style="margin:0;border-radius:14px;box-shadow:0 4px 16px rgba(6,95,70,.06);">
            <div style="font-size:16px;font-weight:800;color:#0f172a;padding-bottom:10px;border-bottom:1px solid #f1f5f9;margin-bottom:12px;">
              分析结论（根据当前筛选条件的真实数据自动生成）
            </div>
            <div v-if="analyticsData && analyticsData.conclusions && analyticsData.conclusions.length" style="display:flex;flex-direction:column;gap:10px;">
              <div v-for="(line, idx) in analyticsData.conclusions" :key="idx" style="display:flex;align-items:flex-start;gap:10px;background:#f0fdf4;border-left:4px solid #00a86b;padding:10px 14px;border-radius:8px;font-size:14px;color:#064e3b;line-height:1.6;">
                <span style="background:#00a86b;color:#fff;border-radius:999px;width:20px;height:20px;display:inline-flex;align-items:center;justify-content:center;font-size:12px;font-weight:800;flex-shrink:0;margin-top:2px;">{{ idx + 1 }}</span>
                <span>{{ line }}</span>
              </div>
            </div>
            <div v-else class="muted" style="font-size:13px;">点击上方「▶ 开始分析」生成实时数据结论。</div>
          </div>
        </div>

        <!-- 全平台所有用户信息 -->
        <div v-if="adminTab === 'users'" class="card">
          <div class="card-title">
            <span>👥 全平台注册用户信息（共 {{ filteredAdminUsers.length }} / {{ adminUsers.length }} 人）</span>
            <button class="btn secondary sm" @click="loadAdminUsers">刷新</button>
          </div>
          <div style="display:flex;gap:10px;flex-wrap:wrap;align-items:center;margin-bottom:14px;">
            <button class="btn sm" :class="adminUserRoleFilter === 'ALL' ? '' : 'secondary'" @click="adminUserRoleFilter = 'ALL'">全部 ({{ adminUsers.length }})</button>
            <button class="btn sm" :class="adminUserRoleFilter === 'STUDENT' ? '' : 'secondary'" @click="adminUserRoleFilter = 'STUDENT'">🎓 学生 ({{ adminUsers.filter(u => u.role === 'STUDENT').length }})</button>
            <button class="btn sm" :class="adminUserRoleFilter === 'RIDER' ? '' : 'secondary'" @click="adminUserRoleFilter = 'RIDER'">🛵 配送员 ({{ adminUsers.filter(u => u.role === 'RIDER').length }})</button>
            <button class="btn sm" :class="adminUserRoleFilter === 'MERCHANT' ? '' : 'secondary'" @click="adminUserRoleFilter = 'MERCHANT'">🏪 商家 ({{ adminUsers.filter(u => u.role === 'MERCHANT').length }})</button>
            <button class="btn sm" :class="adminUserRoleFilter === 'ADMIN' ? '' : 'secondary'" @click="adminUserRoleFilter = 'ADMIN'">🛡️ 管理员 ({{ adminUsers.filter(u => u.role === 'ADMIN').length }})</button>
            <select v-model="adminUserUnivFilter" style="width:auto;min-width:170px;">
              <option :value="0">全部高校</option>
              <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}</option>
            </select>
            <input v-model="adminUserKeyword" placeholder="搜索姓名 / 账号 / 学号 / 手机 / 地址 / 店名..." style="width:260px;" />
          </div>
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>ID</th>
                  <th>头像 / 姓名 / 账号</th>
                  <th>身份角色</th>
                  <th>所属高校 / 食堂店名</th>
                  <th>学号 / 工号</th>
                  <th>联系电话</th>
                  <th>收餐地址 / 配送片区</th>
                  <th>注册时间</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="u in filteredAdminUsers" :key="u.id">
                  <td class="muted">#{{ u.id }}</td>
                  <td>
                    <div style="display:flex;align-items:center;gap:10px;">
                      <img v-if="u.avatar_url" :src="u.avatar_url" style="width:38px;height:38px;border-radius:50%;object-fit:cover;border:2px solid #fed7aa;flex-shrink:0;" />
                      <div v-else style="width:38px;height:38px;border-radius:50%;background:#ffedd5;color:#c2410c;display:flex;align-items:center;justify-content:center;font-weight:800;flex-shrink:0;">{{ (u.nickname || u.username || '?')[0] }}</div>
                      <div>
                        <div style="font-weight:700;">{{ u.nickname }}</div>
                        <div class="muted" style="font-size:12px;">@{{ u.username }}</div>
                      </div>
                    </div>
                  </td>
                  <td>
                    <span class="pill" :class="{ blue: u.role === 'STUDENT', orange: u.role === 'MERCHANT', green: u.role === 'RIDER', red: u.role === 'ADMIN' }">
                      {{ roleLabel(u.role) }}
                    </span>
                  </td>
                  <td>
                    <div>{{ u.university_name || '全平台' }}</div>
                    <div v-if="u.shop_name || u.canteen_name" class="muted" style="font-size:12px;">
                      🏪 {{ u.shop_name || '' }}<span v-if="u.canteen_name">（{{ u.canteen_name }}）</span>
                    </div>
                  </td>
                  <td><code>{{ u.student_no || '—' }}</code></td>
                  <td>{{ u.phone || '—' }}</td>
                  <td class="muted">{{ u.dorm_address || '—' }}</td>
                  <td class="muted" style="font-size:12px;white-space:nowrap;">{{ u.created_at_str || '—' }}</td>
                  <td style="white-space:nowrap;">
                    <button class="btn secondary sm" @click="openAdminEditUser(u)">✏️ 编辑</button>
                    <button v-if="Number(u.id) !== Number(currentUser?.id)" class="btn danger sm" style="margin-left:6px;" @click="removeAdminUser(u)">🗑️ 删除</button>
                  </td>
                </tr>
                <tr v-if="!filteredAdminUsers.length">
                  <td colspan="9" class="muted" style="text-align:center;padding:24px;">暂无符合条件的用户记录</td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- 管理员编辑用户信息弹窗 -->
          <div v-if="editingAdminUser" style="position:fixed;inset:0;background:rgba(15,23,42,.55);z-index:200;display:flex;align-items:center;justify-content:center;padding:16px;" @click.self="editingAdminUser = null">
            <div class="card" style="width:100%;max-width:520px;margin:0;max-height:90vh;overflow:auto;">
              <div class="card-title">
                <span>✏️ 管理用户信息（@{{ editingAdminUser.username }}）</span>
                <button class="btn secondary sm" @click="editingAdminUser = null">关闭</button>
              </div>
              <div class="form-row">
                <div class="form-group"><label>真实姓名 / 昵称</label><input v-model="adminEditForm.nickname" /></div>
                <div class="form-group">
                  <label>身份角色</label>
                  <select v-model="adminEditForm.role">
                    <option value="STUDENT">🎓 学生</option>
                    <option value="RIDER">🛵 配送员</option>
                    <option value="MERCHANT">🏪 商家</option>
                    <option value="ADMIN">🛡️ 管理员</option>
                  </select>
                </div>
              </div>
              <div class="form-row">
                <div class="form-group">
                  <label>所属高校</label>
                  <select v-model="adminEditForm.universityId">
                    <option :value="0">全平台</option>
                    <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}</option>
                  </select>
                </div>
                <div class="form-group"><label>学号 / 工号</label><input v-model="adminEditForm.studentNo" placeholder="学号或工号" /></div>
              </div>
              <div class="form-row">
                <div class="form-group"><label>联系电话</label><input v-model="adminEditForm.phone" placeholder="手机号" /></div>
                <div class="form-group"><label>商家店名（商家可选）</label><input v-model="adminEditForm.shopName" placeholder="档口/店铺名称" /></div>
              </div>
              <div class="form-group"><label>默认收餐地址 / 配送片区</label><input v-model="adminEditForm.dormAddress" placeholder="公寓楼栋与寝室号" /></div>
              <div class="form-group"><label>重置登录密码（留空则不修改）</label><input v-model="adminEditForm.newPassword" type="password" placeholder="输入新密码（≥4位）" /></div>
              <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:14px;">
                <button class="btn secondary" @click="editingAdminUser = null">取消</button>
                <button class="btn" @click="saveAdminEditUser">💾 保存修改</button>
              </div>
            </div>
          </div>
        </div>

        <!-- 高校与食堂接入管理 -->
        <div v-if="adminTab === 'schools'" class="grid-main">
          <div>
            <div class="card">
              <div class="card-title"><span>🏫 已接入高校列表（首批覆盖哈尔滨重点高校）</span><button class="btn secondary sm" @click="loadBase">刷新</button></div>
              <div class="table-wrap">
                <table>
                  <thead><tr><th>高校名称</th><th>简称</th><th>城市 / 城区</th><th>校区地址</th><th>已接入食堂</th><th>在售菜品</th></tr></thead>
                  <tbody>
                    <tr v-for="u in universities" :key="u.id">
                      <td><strong>{{ u.name }}</strong></td>
                      <td><span class="pill blue">{{ u.short_name }}</span></td>
                      <td>{{ u.city }} · {{ u.district }}</td>
                      <td class="muted">{{ u.address }}</td>
                      <td><strong>{{ u.canteen_count }}</strong> 个</td>
                      <td>{{ u.dish_count }} 道</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <div class="card">
              <div class="card-title"><span>🍽️ 全平台已接入食堂列表</span></div>
              <div class="table-wrap">
                <table>
                  <thead><tr><th>所属高校</th><th>食堂名称</th><th>位置</th><th>营业时间</th><th>配送费 / 时效</th><th>评分</th></tr></thead>
                  <tbody>
                    <tr v-for="c in canteens" :key="c.id">
                      <td><span class="pill">{{ c.university_short || c.university_name }}</span></td>
                      <td><strong>{{ c.name }}</strong></td>
                      <td class="muted">{{ c.location }}</td>
                      <td>{{ c.open_hours }}</td>
                      <td>¥{{ c.delivery_fee }} / {{ c.avg_delivery_min }}分钟</td>
                      <td>⭐ {{ c.rating }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>
          </div>

          <div>
            <div class="card">
              <div class="card-title">
                <span>➕ 接入新高校</span>
                <span class="pill blue" style="font-size:11px;">📊 已接入高校地理大数据</span>
              </div>
              <div class="form-row" style="position:relative;">
                <label>高校全称 <span class="muted" style="font-weight:400;font-size:12px;">（输入校名自动联想地址）</span></label>
                <input
                  class="input"
                  v-model="univForm.name"
                  @input="onUnivNameInput"
                  placeholder="输入学校名称，如：哈尔滨医科大学、哈尔滨师范大学、清华大学..."
                />
                <div v-if="univSuggestLoading" class="muted" style="font-size:12px;margin-top:4px;">🔍 正在检索全国高校地理大数据...</div>
                <div v-if="univSuggestions.length" style="margin-top:6px;border:1px solid #fed7aa;background:#fffbf5;border-radius:10px;max-height:220px;overflow-y:auto;box-shadow:0 6px 18px rgba(15,23,42,.08);">
                  <div style="padding:6px 10px;font-size:11px;color:#9a3412;font-weight:700;border-bottom:1px solid #ffedd5;display:flex;justify-content:space-between;">
                    <span>📊 匹配到 {{ univSuggestions.length }} 条高校地址（点击一键填充）</span>
                    <span style="cursor:pointer;color:#64748b;" @click="univSuggestions = []">收起</span>
                  </div>
                  <div
                    v-for="(s, idx) in univSuggestions"
                    :key="idx"
                    @click="applyUnivSuggestion(s)"
                    style="padding:8px 10px;cursor:pointer;border-bottom:1px solid #ffedd5;transition:background .15s;"
                    onmouseover="this.style.background='#ffedd5'"
                    onmouseout="this.style.background='transparent'"
                  >
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:6px;">
                      <strong style="font-size:13px;color:#0f172a;">{{ s.name }} <span v-if="s.campus" class="pill orange" style="font-size:10px;padding:1px 6px;">{{ s.campus }}</span></strong>
                      <span class="muted" style="font-size:11px;">{{ s.city }} · {{ s.district }}</span>
                    </div>
                    <div class="muted" style="font-size:12px;margin-top:2px;">📍 {{ s.address }}</div>
                  </div>
                </div>
              </div>
              <div class="form-row"><label>高校简称</label><input class="input" v-model="univForm.shortName" placeholder="如 哈医大（选择学校后自动填充）" /></div>
              <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                <div><label>城市</label><input class="input" v-model="univForm.city" placeholder="哈尔滨" /></div>
                <div><label>城区</label><input class="input" v-model="univForm.district" placeholder="南岗区" /></div>
              </div>
              <div class="form-row">
                <label>主校区地址</label>
                <input class="input" v-model="univForm.address" placeholder="输入学校名称后可自动匹配多校区地址" />
                <div v-if="univAddressChoices.length" style="display:flex;flex-direction:column;gap:6px;margin-top:6px;">
                  <div class="muted" style="font-size:11px;">📍 可选校区地址（点击切换）：</div>
                  <button
                    v-for="(a, i) in univAddressChoices"
                    :key="i"
                    type="button"
                    class="btn sm"
                    :class="univForm.address === a.address ? '' : 'secondary'"
                    style="text-align:left;justify-content:flex-start;font-size:12px;padding:6px 10px;"
                    @click="applyUnivSuggestion(a, true)"
                  >
                    📍 {{ a.campus ? '[' + a.campus + '] ' : '' }}{{ a.address }}
                  </button>
                </div>
              </div>
              <button class="btn accent" style="width:100%;" @click="addUniversity">确认接入高校</button>
            </div>

            <div class="card">
              <div class="card-title">➕ 接入新食堂</div>
              <div class="form-row"><label>所属高校</label>
                <select class="select" v-model="canteenForm.universityId">
                  <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }} ({{ u.city }})</option>
                </select>
              </div>
              <div class="form-row"><label>食堂名称</label><input class="input" v-model="canteenForm.name" placeholder="如 学子食堂" /></div>
              <div class="form-row"><label>食堂位置</label><input class="input" v-model="canteenForm.location" placeholder="如 校本部南区" /></div>
              <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr;gap:8px;">
                <div><label>营业时间</label><input class="input" v-model="canteenForm.openHours" /></div>
                <div><label>配送费 (元)</label><input class="input" type="number" step="0.5" v-model="canteenForm.deliveryFee" /></div>
              </div>
              <div class="form-row"><label>特色简介</label><textarea class="textarea" rows="2" v-model="canteenForm.description"></textarea></div>
              <button class="btn" style="width:100%;" @click="addCanteen">确认接入食堂</button>
            </div>
          </div>
        </div>

        <div v-if="adminTab === 'orders'" class="card">
          <div class="card-title"><span>全局外卖订单与骑手调度</span><button class="btn secondary sm" @click="loadAdminData">刷新</button></div>
          <div class="table-wrap">
            <table>
              <thead><tr><th>单号</th><th>食堂</th><th>学生 / 地址</th><th>金额</th><th>送达时间</th><th>状态</th><th>指派骑手与流转</th></tr></thead>
              <tbody>
                <tr v-for="o in orders" :key="o.id">
                  <td>{{ o.order_no }}</td><td>{{ o.canteen_name }}</td>
                  <td>{{ o.student_name }}<div class="muted">{{ o.delivery_address }}</div></td>
                  <td><strong>¥{{ o.total_amount }}</strong></td>
                  <td>
                    <div class="muted" v-if="o.estimated_delivery_str">预计：{{ o.estimated_delivery_str }}</div>
                    <div style="color:var(--success);font-size:12px;font-weight:600;" v-if="o.delivered_time_str">送达：{{ o.delivered_time_str }}</div>
                  </td>
                  <td><span class="pill" :class="statusColor(o.status)">{{ statusLabel(o.status) }}</span></td>
                  <td>
                    <div style="display:flex;gap:6px;flex-wrap:wrap;align-items:center;">
                      <select class="select" style="width:150px;" v-model="riderAssign[o.id]">
                        <option value="">选择配送骑手</option>
                        <option v-for="r in riders" :key="r.id" :value="r.id">{{ r.name }}</option>
                      </select>
                      <button v-if="o.status === 'PENDING'" class="btn sm secondary" @click="setStatus(o.id, 'PREPARING')">接单制作</button>
                      <button v-if="o.status === 'PENDING' || o.status === 'PREPARING'" class="btn sm" @click="setStatus(o.id, 'DELIVERING', riderAssign[o.id])">派单配送</button>
                      <button v-if="o.status === 'DELIVERING'" class="btn sm accent" @click="setStatus(o.id, 'COMPLETED')">确认送达</button>
                    </div>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>

        <div v-if="adminTab === 'dishes'" class="grid-main">
          <div class="card">
            <div class="card-title">全平台菜品列表</div>
            <div class="table-wrap">
              <table>
                <thead><tr><th>菜品</th><th>食堂 / 档口</th><th>分类</th><th>价格</th><th>月销</th><th>操作</th></tr></thead>
                <tbody>
                  <tr v-for="d in allDishes" :key="d.id">
                    <td>
                      <div style="display:flex;align-items:center;gap:8px;">
                        <img v-if="d.image_url" :src="d.image_url" alt="菜品" style="width:44px;height:44px;object-fit:cover;border-radius:8px;" />
                        <strong>{{ d.name }}</strong>
                      </div>
                    </td><td>{{ d.canteen_name }} · {{ d.stall_name }}</td><td><span class="pill">{{ d.category }}</span></td><td>¥{{ d.price }}</td><td>{{ d.monthly_sales }}</td>
                    <td><button class="btn danger sm" @click="removeDish(d.id)">下架</button></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>
          <div class="card">
            <div class="card-title">新增上架菜品</div>
            <div class="form-row">
              <label>所属食堂（可下拉选择或直接编写新食堂）</label>
              <input class="input" list="admin-canteen-presets" v-model.trim="dishForm.canteenName" placeholder="选择已有食堂或手动输入食堂名称" />
              <datalist id="admin-canteen-presets">
                <option v-for="c in canteens" :key="c.id" :value="c.name"></option>
              </datalist>
            </div>
            <div class="form-row"><label>档口名称</label><input class="input" v-model="dishForm.stallName" /></div>
            <div class="form-row"><label>菜品名称</label><input class="input" v-model="dishForm.name" /></div>
            <div class="form-row">
              <label>分类（可下拉选择或自行编写）</label>
              <input class="input" list="admin-category-presets" v-model.trim="dishForm.category" maxlength="20" placeholder="如 主食、面食、东北铁锅、麻辣香锅" />
              <datalist id="admin-category-presets">
                <option value="主食"></option><option value="面食"></option><option value="轻食"></option><option value="饮品"></option><option value="小吃"></option><option value="盖浇饭"></option><option value="烧腊"></option><option value="麻辣烫"></option>
              </datalist>
            </div>
            <div class="form-row"><label>价格 (元)</label><input class="input" type="number" step="0.5" v-model="dishForm.price" /></div>
            <div class="form-row">
              <label>菜品图片（可选，支持本地上传）</label>
              <input type="file" accept="image/*" @change="handleDishImageUpload" />
              <img v-if="dishForm.imageUrl" :src="dishForm.imageUrl" alt="预览" style="width:100%;max-height:140px;object-fit:cover;border-radius:10px;margin-top:8px;" />
            </div>
            <div class="form-row"><label>简介</label><textarea class="textarea" rows="2" v-model="dishForm.description"></textarea></div>
            <button class="btn" style="width:100%;" @click="addDish">上架菜品</button>
          </div>
        </div>

        <div v-if="adminTab === 'reviews'" class="card">
          <div class="card-title">全平台点评回复管理</div>
          <div v-for="r in reviews" :key="r.id" style="border-bottom:1px solid var(--border);padding:12px 0;">
            <div style="display:flex;justify-content:space-between;"><strong>{{ r.user_nickname }} → {{ r.canteen_name }} ({{ r.dish_name }})</strong><span class="pill orange">{{ r.rating }} 星</span></div>
            <p style="margin:6px 0;font-size:13px;">{{ r.content }}</p>
            <div style="display:flex;gap:8px;margin-top:6px;">
              <input class="input" v-model="replyInputs[r.id]" :placeholder="r.reply || '输入官方回复...'" />
              <button class="btn sm accent" @click="sendReply(r.id)">保存回复</button>
            </div>
          </div>
        </div>

        <div v-if="adminTab === 'aiReport'" class="card">
          <div class="card-title"><span>🧠 百度千帆 AI 运营分析报告</span><button class="btn accent" @click="runAiReport">✨ 生成实时报告</button></div>
          <div v-for="rep in aiReports" :key="rep.id" style="border:1px solid var(--border);border-radius:10px;padding:14px;margin-bottom:12px;background:#f8fafc;">
            <div style="display:flex;justify-content:space-between;"><strong>{{ rep.title }}</strong><span class="pill blue">{{ rep.provider }}</span></div>
            <pre style="white-space:pre-wrap;font-family:inherit;font-size:13px;margin-top:8px;line-height:1.7;">{{ rep.summary }}</pre>
          </div>
        </div>

        <div v-if="adminTab === 'infra'" class="card">
          <div class="card-title"><span>🖥️ 三节点集群巡检</span><button class="btn secondary sm" @click="loadHealth">重新检测</button></div>
          <div v-if="health" class="stats-grid">
            <div class="stat-box"><div class="muted">node1 · MySQL 8.0</div><div class="stat-val"><span class="pill" :class="health.mysql?.status === 'UP' ? 'green' : 'red'">{{ health.mysql?.status }}</span></div></div>
            <div class="stat-box"><div class="muted">node1 · Redis</div><div class="stat-val"><span class="pill" :class="health.redis?.status === 'UP' ? 'green' : 'red'">{{ health.redis?.status }}</span></div></div>
            <div class="stat-box"><div class="muted">node2 · Spring Boot</div><div class="stat-val"><span class="pill green">UP</span></div></div>
            <div class="stat-box"><div class="muted">AI 智能客服</div><div class="stat-val"><span class="pill orange">{{ health.chatglm?.status }}</span></div></div>
          </div>
        </div>
      </template>
    </div>

    <!-- 菜品详情弹窗（点击任意菜品图/轮播图打开） -->
    <div v-if="detailDish" class="web-modal-mask" @click.self="detailDish = null">
      <div class="web-modal-card">
        <div style="position:relative;">
          <img :src="detailDish.image_url" alt="菜品大图" style="width:100%;height:260px;object-fit:cover;display:block;" />
          <button class="btn secondary sm" style="position:absolute;top:14px;right:14px;border-radius:999px;" @click="detailDish = null">✕ 关闭</button>
          <span v-if="detailDish.discountLabel" style="position:absolute;top:14px;left:14px;background:#2563eb;color:#fff;font-size:12px;font-weight:800;padding:4px 12px;border-radius:999px;">{{ detailDish.discountLabel }} 限时特惠</span>
        </div>
        <div style="padding:20px;">
          <div style="display:flex;justify-content:space-between;align-items:baseline;">
            <div>
              <span class="dish-price" style="font-size:26px;">¥{{ detailDish.displayPrice || detailDish.price }}</span>
              <span v-if="detailDish.isFlash" class="muted" style="text-decoration:line-through;margin-left:8px;">¥{{ detailDish.origPriceStr }}</span>
            </div>
            <span class="pill">月销 {{ detailDish.salesCount || detailDish.monthly_sales }} · 库存 {{ detailDish.stock || 99 }}</span>
          </div>
          <h3 style="margin-top:10px;font-size:20px;">{{ detailDish.name }}</h3>
          <p class="muted" style="margin-top:6px;font-size:13px;">{{ detailDish.description || '本校食堂新鲜现做，品质保障，支持校园送餐与预约自提。' }}</p>

          <div style="display:flex;align-items:center;gap:12px;margin-top:14px;padding:12px;background:#f8fafc;border-radius:12px;cursor:pointer;" @click="enterStallByDish(detailDish); detailDish = null">
            <img v-if="detailDish.stall_image_url" :src="detailDish.stall_image_url" alt="餐口" style="width:84px;height:56px;object-fit:cover;border-radius:8px;flex-shrink:0;" />
            <div style="flex:1;min-width:0;">
              <div style="font-weight:800;font-size:14px;">🏪 {{ detailDish.stall_name }}</div>
              <div class="muted">{{ detailDish.canteen_name }} · 点击进入本档口点餐 ›</div>
            </div>
          </div>

          <div style="display:flex;align-items:center;justify-content:space-between;margin-top:16px;gap:10px;">
            <div style="display:flex;align-items:center;gap:8px;">
              <span class="muted">份数：</span>
              <button class="btn secondary sm" @click="detailQty = Math.max(1, detailQty - 1)">-</button>
              <strong>{{ detailQty }}</strong>
              <button class="btn secondary sm" @click="detailQty = Math.min(20, detailQty + 1)">+</button>
            </div>
            <div style="display:flex;gap:8px;">
              <button class="btn secondary" @click="addDetailToCart">加入购物车</button>
              <button class="btn accent" @click="quickOrderDetail">立即下单</button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 全角色通用个人中心弹窗（学生 / 配送员 / 商家 / 管理员均可使用） -->
    <div v-if="showProfileModal" class="web-modal-mask" @click.self="showProfileModal = false">
      <div class="web-modal-card" style="padding:24px;">
        <div class="card-title">
          <span>👤 个人中心 · 我的资料</span>
          <button class="btn secondary sm" @click="showProfileModal = false">✕ 关闭</button>
        </div>

        <div style="display:flex;align-items:center;gap:16px;background:#fff7ed;border:1px solid #fed7aa;padding:14px;border-radius:14px;margin-bottom:16px;">
          <img v-if="profileForm.avatarUrl" :src="profileForm.avatarUrl" alt="头像" style="width:68px;height:68px;border-radius:50%;object-fit:cover;border:3px solid #f97316;flex-shrink:0;" />
          <div v-else style="width:68px;height:68px;border-radius:50%;background:linear-gradient(135deg,#f97316,#e4532c);color:#fff;display:flex;align-items:center;justify-content:center;font-size:26px;font-weight:900;flex-shrink:0;">
            {{ currentUser.nickname ? currentUser.nickname[0] : '我' }}
          </div>
          <div style="flex:1;min-width:0;">
            <div style="font-weight:800;font-size:16px;">{{ currentUser.nickname }} <span class="pill orange">{{ roleLabel(currentUser.role) }}</span></div>
            <div class="muted" style="margin:4px 0 6px;">账号：{{ currentUser.username }} · 🏫 {{ currentUser.university_name || '全平台' }}</div>
            <input type="file" accept="image/*" @change="handleProfileAvatarUpload" style="font-size:12px;" />
          </div>
        </div>

        <div class="form-row">
          <label>所属学校</label>
          <select class="select" v-model.number="profileForm.universityId">
            <option v-for="u in universities" :key="u.id" :value="u.id">{{ u.name }}（{{ u.city }}）</option>
          </select>
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <div class="form-row"><label>学号 / 工号</label><input class="input" v-model="profileForm.studentNo" placeholder="请输入学号或工号" /></div>
          <div class="form-row"><label>真实姓名</label><input class="input" v-model="profileForm.nickname" placeholder="请输入真实姓名" /></div>
        </div>
        <div style="display:grid;grid-template-columns:1fr 1fr;gap:10px;">
          <div class="form-row"><label>联系电话</label><input class="input" v-model="profileForm.phone" placeholder="请输入联系电话" /></div>
          <div class="form-row"><label>修改密码（留空则不变，≥4位）</label><input class="input" type="password" v-model="profileForm.newPassword" placeholder="输入新密码..." /></div>
        </div>
        <div class="form-row"><label>{{ currentUser.role === 'RIDER' ? '负责配送片区' : '默认收餐地址 / 宿舍' }}</label><input class="input" v-model="profileForm.dormAddress" placeholder="如：A01学生公寓 402室" /></div>

        <div v-if="currentUser.role === 'MERCHANT'" class="form-row">
          <label>商家店名 / 档口名称</label>
          <input class="input" v-model="profileForm.shopName" placeholder="如：1F-东北风味" />
        </div>

        <div style="display:flex;gap:10px;margin-top:14px;">
          <button class="btn" style="flex:1;" @click="saveWebProfile">💾 保存个人信息</button>
          <button class="btn danger" @click="showProfileModal = false; handleLogout()">🔄 切换账号</button>
        </div>
      </div>
    </div>

    <!-- 全角色通用投诉与反馈中心弹窗（学生可提交，商家/配送员/管理员可查看并回复处理） -->
    <div v-if="showComplaintsModal" class="web-modal-mask" @click.self="showComplaintsModal = false">
      <div class="web-modal-card" style="padding:24px;max-width:740px;width:94%;max-height:88vh;overflow-y:auto;">
        <div class="card-title">
          <span>📢 校园用餐投诉与反馈中心（{{ isComplaintHandler ? '商家 / 配送员 / 管理员处理台' : '我的反馈' }}）</span>
          <div style="display:flex;gap:8px;">
            <button class="btn secondary sm" @click="loadComplaints">刷新</button>
            <button class="btn secondary sm" @click="showComplaintsModal = false">✕ 关闭</button>
          </div>
        </div>

        <!-- 提交投诉表单（学生默认展开，管理员/商家/配送员可按需提交） -->
        <div v-if="!isComplaintHandler || showComplaintForm" style="background:#fff7ed;border:1px solid #fed7aa;border-radius:12px;padding:14px;margin-bottom:16px;">
          <div style="font-weight:800;margin-bottom:10px;color:#9a3412;">✍️ 提交新投诉 / 反馈</div>
          <div class="form-row" style="display:grid;grid-template-columns:1fr 1fr 1fr;gap:8px;">
            <div>
              <label>投诉类型</label>
              <select class="select" v-model="complaintForm.targetType">
                <option value="MERCHANT">🏪 商家菜品</option>
                <option value="RIDER">🛵 配送服务</option>
                <option value="PLATFORM">📦 餐柜/平台</option>
              </select>
            </div>
            <div>
              <label>涉及食堂（可选）</label>
              <select class="select" v-model="complaintForm.canteenId">
                <option :value="0">不指定具体食堂</option>
                <option v-for="c in canteens" :key="c.id" :value="c.id">{{ c.name }}</option>
              </select>
            </div>
            <div>
              <label>关联订单号（可选）</label>
              <input class="input" v-model="complaintForm.orderNo" placeholder="如 CD20261223001" />
            </div>
          </div>
          <div class="form-row"><label>投诉标题</label><input class="input" v-model="complaintForm.title" placeholder="简述问题，如：配送超时 / 餐盒漏汤" /></div>
          <div class="form-row"><label>详细说明</label><textarea class="textarea" rows="2" v-model="complaintForm.content" placeholder="请详细说明情况（文明用语，违规词汇将被拦截）"></textarea></div>
          <button class="btn" @click="submitWebComplaint">📨 提交投诉反馈</button>
        </div>

        <!-- 筛选与列表 -->
        <div style="display:flex;gap:8px;flex-wrap:wrap;align-items:center;margin-bottom:12px;">
          <button class="btn sm" :class="complaintStatusFilter === 'ALL' ? '' : 'secondary'" @click="complaintStatusFilter = 'ALL'">全部 ({{ complaints.length }})</button>
          <button class="btn sm" :class="complaintStatusFilter === 'PENDING' ? '' : 'secondary'" @click="complaintStatusFilter = 'PENDING'">待处理 ({{ complaints.filter(c => c.status === 'PENDING').length }})</button>
          <button class="btn sm" :class="complaintStatusFilter === 'PROCESSING' ? '' : 'secondary'" @click="complaintStatusFilter = 'PROCESSING'">处理中</button>
          <button class="btn sm" :class="complaintStatusFilter === 'RESOLVED' ? '' : 'secondary'" @click="complaintStatusFilter = 'RESOLVED'">已处理</button>
          <button v-if="isComplaintHandler" class="btn secondary sm" style="margin-left:auto;" @click="showComplaintForm = !showComplaintForm">{{ showComplaintForm ? '收起表单' : '+ 发起反馈' }}</button>
        </div>

        <div v-if="!filteredComplaints.length" class="muted" style="text-align:center;padding:24px;">暂无投诉反馈记录</div>
        <div v-for="cp in filteredComplaints" :key="cp.id" style="border:1px solid var(--border);border-radius:12px;padding:14px;margin-bottom:12px;background:#f8fafc;">
          <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;flex-wrap:wrap;">
            <div style="display:flex;gap:6px;align-items:center;">
              <span class="pill" :class="{ orange: cp.target_type === 'MERCHANT', green: cp.target_type === 'RIDER', blue: cp.target_type === 'PLATFORM' }">
                {{ cp.target_type === 'MERCHANT' ? '🏪 商家菜品' : (cp.target_type === 'RIDER' ? '🛵 配送服务' : '📦 餐柜/平台') }}
              </span>
              <span class="pill" :class="{ red: cp.status === 'PENDING', orange: cp.status === 'PROCESSING', green: cp.status === 'RESOLVED' }">
                {{ cp.status === 'PENDING' ? '待处理' : (cp.status === 'PROCESSING' ? '处理中' : '已处理') }}
              </span>
              <strong>{{ cp.title }}</strong>
            </div>
            <span class="muted" style="font-size:12px;">{{ cp.created_at_str }}</span>
          </div>
          <p style="margin:8px 0;font-size:14px;">{{ cp.content }}</p>
          <div class="muted" style="font-size:12px;">
            👤 投诉人：{{ cp.user_nickname || '同学' }}
            <span v-if="cp.university_short"> · 🏫 {{ cp.university_short }}</span>
            <span v-if="cp.canteen_name"> · 🍽️ {{ cp.canteen_name }}</span>
            <span v-if="cp.order_no"> · 订单 {{ cp.order_no }}</span>
          </div>
          <div v-if="cp.reply" style="margin-top:8px;padding:8px 12px;background:#ecfdf5;border-left:4px solid #10b981;border-radius:6px;font-size:13px;color:#065f46;">
            ✅ {{ roleLabel(cp.replied_role) }} {{ cp.replied_by }} 回复：{{ cp.reply }}
          </div>
          <div v-if="isComplaintHandler" style="display:flex;gap:8px;margin-top:10px;align-items:center;">
            <input class="input" style="flex:1;" v-model="complaintReplyMap[cp.id]" placeholder="输入处理回复内容..." />
            <button class="btn secondary sm" @click="handleWebComplaint(cp.id, 'PROCESSING')">处理中</button>
            <button class="btn accent sm" @click="handleWebComplaint(cp.id, 'RESOLVED')">回复并办结</button>
          </div>
        </div>
      </div>
    </div>

    <!-- 全局可拖拽悬浮 AI小助手按钮（支持鼠标/触屏自由拖动，点击展开对话窗） -->
    <div
      @mousedown="startAiDrag"
      @touchstart.passive="startAiDrag"
      @click="onAiFabClick"
      title="按住可自由拖动，点击召唤 AI 小助手"
      :style="{
        position: 'fixed',
        left: aiFabPos.x + 'px',
        top: aiFabPos.y + 'px',
        width: '62px',
        height: '62px',
        borderRadius: '50%',
        background: 'linear-gradient(135deg,#2563eb 0%,#7c3aed 100%)',
        color: '#fff',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        cursor: aiDragging ? 'grabbing' : 'grab',
        boxShadow: aiDragging ? '0 14px 36px rgba(37,99,235,.55)' : '0 10px 28px rgba(37,99,235,.42)',
        transform: aiDragging ? 'scale(1.06)' : 'scale(1)',
        transition: aiDragging ? 'none' : 'box-shadow .2s, transform .2s',
        zIndex: 185,
        userSelect: 'none',
        touchAction: 'none'
      }"
    >
      <span style="font-size:22px;line-height:1;">🤖</span>
      <span style="font-size:11px;font-weight:800;margin-top:2px;">AI助手</span>
    </div>

    <!-- 悬浮 AI 小助手对话窗（随悬浮球位置智能弹出在视口内） -->
    <div v-if="showAiDrawer" :style="aiDrawerStyle">
      <div style="background:linear-gradient(135deg,#2563eb 0%,#7c3aed 100%);color:#fff;padding:14px 16px;display:flex;justify-content:space-between;align-items:center;">
        <div>
          <div style="font-weight:800;font-size:15px;">🤖 智膳校园 AI 小助手</div>
          <div style="font-size:11px;opacity:.85;">菜品推荐 · 配送进度 · 投诉与餐柜指引</div>
        </div>
        <button class="btn secondary sm" style="padding:4px 10px;" @click="showAiDrawer = false">✕</button>
      </div>
      <div style="flex:1;overflow-y:auto;padding:12px;background:#f8fafc;display:flex;flex-direction:column;gap:10px;">
        <div v-for="(m, idx) in aiMessages" :key="idx" :style="{ alignSelf: m.role === 'user' ? 'flex-end' : 'flex-start', maxWidth: '85%', padding: '9px 12px', borderRadius: '12px', fontSize: '13px', lineHeight: '1.5', background: m.role === 'user' ? '#2563eb' : '#fff', color: m.role === 'user' ? '#fff' : '#0f172a', border: m.role === 'user' ? 'none' : '1px solid #e2e8f0', whiteSpace: 'pre-wrap' }">
          {{ m.content }}
        </div>
        <div v-if="aiLoading" class="muted" style="font-size:12px;">🤖 AI 小助手正在思考中...</div>
      </div>
      <div style="padding:8px 10px;border-top:1px solid #e2e8f0;display:flex;gap:6px;flex-wrap:wrap;background:#fff;">
        <button class="btn secondary sm" style="font-size:11px;padding:3px 8px;" @click="aiInput = '今天推荐什么好吃的？'; sendAi()">🍲 推荐菜品</button>
        <button class="btn secondary sm" style="font-size:11px;padding:3px 8px;" @click="aiInput = '查一下我的外卖送达时间'; sendAi()">⏱️ 查送达时间</button>
        <button class="btn secondary sm" style="font-size:11px;padding:3px 8px;" @click="aiInput = '餐柜打不开怎么办？'; sendAi()">📦 餐柜帮助</button>
      </div>
      <div style="padding:10px;border-top:1px solid #e2e8f0;display:flex;gap:8px;background:#fff;">
        <input class="input" style="flex:1;" v-model="aiInput" @keyup.enter="sendAi" placeholder="问我任何校园用餐问题..." />
        <button class="btn" :disabled="aiLoading" @click="sendAi">发送</button>
      </div>
    </div>

    <div v-if="toast" class="toast">{{ toast }}</div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { api } from './api'

const roleDefs = [
  { code: 'STUDENT', label: '学生', icon: '🎓', demoUser: 'student', demoPass: '123456' },
  { code: 'RIDER', label: '配送员', icon: '🛵', demoUser: 'rider', demoPass: '123456' },
  { code: 'MERCHANT', label: '商家', icon: '🏪', demoUser: 'merchant', demoPass: '123456' },
  { code: 'ADMIN', label: '管理员', icon: '🛡️', demoUser: 'admin', demoPass: 'admin123' }
]

const currentUser = ref(null)
const activeRole = ref('STUDENT')
const authMode = ref('login')
const loginForm = ref({ role: 'STUDENT', username: 'student', password: '123456' })
const regForm = ref({ role: 'STUDENT', universityId: 1, studentNo: '', username: '', password: '', nickname: '', phone: '', dormAddress: '', canteenId: 1, shopName: '', shopImageUrl: '', avatarUrl: '' })

const studentTab = ref('order')
const merchantTab = ref('orders')
const adminTab = ref('analytics')
const toast = ref('')

const adminUsers = ref([])
const adminUserRoleFilter = ref('ALL')
const adminUserUnivFilter = ref(0)
const adminUserKeyword = ref('')
const filteredAdminUsers = computed(() => {
  const kw = adminUserKeyword.value.trim().toLowerCase()
  return adminUsers.value.filter(u => {
    if (adminUserRoleFilter.value !== 'ALL' && u.role !== adminUserRoleFilter.value) return false
    if (Number(adminUserUnivFilter.value) > 0 && Number(u.university_id) !== Number(adminUserUnivFilter.value)) return false
    if (kw) {
      const hay = [u.username, u.nickname, u.student_no, u.phone, u.dorm_address, u.shop_name, u.university_name, u.canteen_name]
        .filter(Boolean).join(' ').toLowerCase()
      if (!hay.includes(kw)) return false
    }
    return true
  })
})

const universities = ref([])
const selectedUniversityId = ref(1)
const canteens = ref([])
const selectedCanteenId = ref(0)
const selectedCategory = ref('全部')
const keyword = ref('')
const dishes = ref([])
const allDishes = ref([])
const cart = ref([])
const orders = ref([])
const riders = ref([])
const reviews = ref([])
const stats = ref(null)
const health = ref(null)
const aiReports = ref([])
const riderAssign = ref({})
const replyInputs = ref({})

// ===== 同步小程序端：5秒轮播、公告、五宫格、秒杀倒计时、食堂档口与菜品详情 =====
const SHOP_COLORS = ['#dc2626', '#ea580c', '#d97706', '#059669', '#2563eb', '#7c3aed']
const bannerIdx = ref(0)
const noticeIdx = ref(0)
const remainSec = ref(6330)
const countdown = ref({ h: '01', m: '45', s: '30' })
const stallKeyword = ref('')
const stallSortBy = ref('default')
const stallCanteenFilter = ref(0)
const activeStall = ref(null)
const activeStallCategory = ref('全部菜品')
const detailDish = ref(null)
const detailQty = ref(1)

const webAnnouncements = [
  { title: '招募学生兼职配送员！每单高额补贴，课余时间自由接单！', detail: '本校在校生均可申请成为校园配送员，校内短距配送安全便捷，每单享配送费全额补贴+午晚高峰冲单奖。' },
  { title: '今日限时秒杀已开启！精选食堂招牌菜品 8.5 折起！', detail: '每日午晚饭点开启校园限时秒杀专区，本校实名认证学生下单立享特惠价，先到先得。' },
  { title: '温馨提示：午高峰 11:30-12:30 建议提前使用「预约自提」免排队！', detail: '点击首页「预约自提」即可切换到店自取模式，免配送费且预计 10 分钟即可取餐。' }
]
const webQuickNavs = [
  { key: 'stalls', label: '食堂档口', icon: '🏪', bg: '#4fc3f7' },
  { key: 'flash', label: '限时秒杀', icon: '⚡', bg: '#ff5252' },
  { key: 'hot', label: '热推餐厅', icon: '🔥', bg: '#ff7043' },
  { key: 'light', label: '轻食饮品', icon: '🥤', bg: '#fbbf24' },
  { key: 'pickup', label: '预约自提', icon: '🛍️', bg: '#34d399' }
]
const currentNotice = computed(() => webAnnouncements[noticeIdx.value % webAnnouncements.length])

function decorateWebDish(d, idx) {
  const rawStall = (d.stall_name || '校园美食档口').trim()
  const cleanName = rawStall.replace(/^[0-9A-Za-z]+F[-—\s]*/i, '') || rawStall
  const isFlash = idx < 6
  const rate = idx % 2 === 0 ? 0.9 : 0.85
  const orig = Number(d.price || 15)
  const flash = (orig * rate).toFixed(2)
  return {
    ...d,
    shopBadge: cleanName.slice(0, 2),
    shopColor: SHOP_COLORS[(d.id || idx) % SHOP_COLORS.length],
    isFlash,
    discountLabel: isFlash ? (idx % 2 === 0 ? '9折' : '8.5折') : '',
    origPriceStr: orig.toFixed(2),
    flashPriceStr: flash,
    displayPrice: isFlash ? flash : orig.toFixed(2),
    salesCount: Number(d.monthly_sales || 120) + ((d.id || 1) * 137)
  }
}

const orderForm = ref({ deliveryType: 'DELIVERY', deliveryAddress: '', studentName: '', studentPhone: '', remark: '' })
const reviewForm = ref({ canteenId: 1, dishId: '', rating: 5, tasteScore: 5, deliveryScore: 5, content: '', imageUrl: '' })
const dishForm = ref({ canteenId: 1, canteenName: '', stallName: '1F-招牌档口', name: '', category: '主食', price: 15, description: '' })
const univForm = ref({ name: '', shortName: '', city: '哈尔滨', district: '南岗区', address: '' })
const canteenForm = ref({ universityId: 1, name: '', location: '', openHours: '06:30-21:30', deliveryFee: 2, avgDeliveryMin: 20, description: '' })

const chatMessages = ref([{ role: 'bot', text: '同学你好！我是智膳校园 AI 智能客服，已接入哈尔滨工业大学、哈尔滨工程大学、东北林大、东北农大、黑大等食堂信息，欢迎咨询！' }])
const chatHistory = ref([])
const chatInput = ref('')
const chatLoading = ref(false)

function showToast(msg) { toast.value = msg; setTimeout(() => { toast.value = '' }, 2800) }
function roleLabel(r) { return { STUDENT: '学生', RIDER: '配送员', MERCHANT: '商家', ADMIN: '管理员' }[r] || r }
function statusLabel(s) { return { PENDING: '待接单', PREPARING: '制作中', DELIVERING: '骑手配送中', COMPLETED: '已送达', CANCELLED: '已取消' }[s] || s }
function statusColor(s) { return { PENDING: 'orange', PREPARING: 'blue', DELIVERING: 'blue', COMPLETED: 'green', CANCELLED: 'red' }[s] || '' }

function pickRole(r) {
  loginForm.value.role = r.code
  loginForm.value.username = r.demoUser
  loginForm.value.password = r.demoPass
}

async function handleLogin() {
  try {
    const res = await api.login(loginForm.value)
    localStorage.setItem('campus_token', res.token)
    setLoggedInUser(res.user)
    showToast(`欢迎回来，${res.user.nickname}（${roleLabel(res.user.role)}）`)
  } catch (e) { showToast(e.message) }
}

function isValidChinesePhone(phone) {
  const s = String(phone || '').trim()
  if (!/^1(3[0-9]|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8[0-9]|9[0-35-9])\d{8}$/.test(s)) return false
  const tail = s.slice(3)
  if (/^(\d)\1{7}$/.test(tail)) return false
  if (['12345678', '87654321', '00138000', '00000001'].includes(tail)) return false
  return true
}

async function handleRegister() {
  if (!isValidChinesePhone(regForm.value.phone)) {
    return showToast('请输入真实有效的11位中国大陆手机号码（不支持空号、全同号或连续测试假号）')
  }
  try {
    await api.register(regForm.value)
    // 注册成功后自动登录并直接跳转到所选学校页面
    const loginRes = await api.login({
      role: regForm.value.role,
      username: regForm.value.username,
      password: regForm.value.password
    })
    localStorage.setItem('campus_token', loginRes.token)
    await setLoggedInUser(loginRes.user)
    showToast(`注册成功！已为您分配至「${loginRes.user.university_name || '所属学校'}」页面`)
  } catch (e) { showToast(e.message) }
}

const showProfileModal = ref(false)
const profileForm = ref({ universityId: 1, studentNo: '', nickname: '', phone: '', dormAddress: '', shopName: '', avatarUrl: '', newPassword: '' })

function openProfileModal() {
  const u = currentUser.value || {}
  profileForm.value = {
    universityId: Number(u.university_id || 1),
    studentNo: u.student_no || '',
    nickname: u.nickname || '',
    phone: u.phone || '',
    dormAddress: u.dorm_address || '',
    shopName: u.shop_name || '',
    avatarUrl: u.avatar_url || '',
    newPassword: ''
  }
  showProfileModal.value = true
}

function openProfileTab() {
  openProfileModal()
}

async function handleRegAvatarUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const res = await api.uploadFile(file)
    regForm.value.avatarUrl = res.url
    showToast('个人头像上传成功')
  } catch (err) { showToast(err.message) }
}

async function handleProfileAvatarUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const res = await api.uploadFile(file)
    profileForm.value.avatarUrl = res.url
    showToast('头像已上传，点击「保存个人信息」生效')
  } catch (err) { showToast(err.message) }
}

async function saveWebProfile() {
  try {
    const updated = await api.updateProfile(profileForm.value)
    currentUser.value = updated
    if (updated.university_id) selectedUniversityId.value = Number(updated.university_id)
    orderForm.value.studentName = updated.nickname || ''
    orderForm.value.studentPhone = updated.phone || ''
    orderForm.value.deliveryAddress = updated.dorm_address || ''
    profileForm.value.newPassword = ''
    showProfileModal.value = false
    showToast('个人信息修改成功！')
    await loadBase()
  } catch (e) { showToast(e.message) }
}

async function handleLogout() {
  try { await api.logout() } catch {}
  localStorage.removeItem('campus_token')
  currentUser.value = null
  showToast('已安全退出登录')
}

async function handleRegShopImageUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const res = await api.uploadFile(file)
    regForm.value.shopImageUrl = res.url
    showToast(`店铺图片上传成功 (${res.storage})`)
  } catch (err) { showToast(err.message) }
}

async function setLoggedInUser(u) {
  currentUser.value = u
  activeRole.value = u.role
  if (u.university_id) {
    selectedUniversityId.value = Number(u.university_id)
  }
  orderForm.value.studentName = u.nickname || ''
  orderForm.value.studentPhone = u.phone || ''
  orderForm.value.deliveryAddress = u.dorm_address || ((u.university_short || '校园') + ' 学生公寓')
  if (u.canteen_id) dishForm.value.canteenId = Number(u.canteen_id)
  if (u.shop_name) dishForm.value.stallName = u.shop_name
  if (u.shop_image_url) dishForm.value.stallImageUrl = u.shop_image_url
  await loadBase()
  if (u.role === 'ADMIN') await loadAdminData()
}

function switchView(role) {
  activeRole.value = role
  if (role === 'ADMIN') loadAdminData()
  else loadBase()
}

const regCanteens = computed(() => {
  const list = canteens.value.filter(c => Number(c.university_id) === Number(regForm.value.universityId))
  return list.length ? list : canteens.value
})
function onRegUniversityChange() {
  const list = regCanteens.value
  if (list.length) regForm.value.canteenId = list[0].id
}
const currentUniversityName = computed(() => {
  const u = universities.value.find(x => Number(x.id) === Number(selectedUniversityId.value))
  return u ? u.name : '哈尔滨高校'
})
const filteredCanteens = computed(() => {
  const list = canteens.value.filter(c => Number(c.university_id) === Number(selectedUniversityId.value))
  return list.length ? list : canteens.value
})
const schoolCanteenIds = computed(() => new Set(filteredCanteens.value.map(c => Number(c.id))))
const schoolAllDishes = computed(() => {
  const list = allDishes.value.filter(d => schoolCanteenIds.value.has(Number(d.canteen_id)))
  return (list.length ? list : allDishes.value).map((d, i) => decorateWebDish(d, i))
})
const webDecoratedDishes = computed(() => dishes.value.map((d, i) => decorateWebDish(d, i)))
const webFlashDishes = computed(() => schoolAllDishes.value.filter(d => d.isFlash).slice(0, 6))

const webBanners = computed(() => {
  const noticeSlide = {
    id: 'notice',
    type: 'notice',
    title: '温馨提示',
    desc: '请在收到送达信息后，2小时内到餐柜取餐，如遇特殊情况不能开柜，可联系骑手为您远程开柜。'
  }
  const promoTags = ['限时秒杀 8.5折起', '热推食堂招牌', '预约自提免配送费']
  const promoBgs = [
    'linear-gradient(135deg, #e4532c 0%, #f97316 100%)',
    'linear-gradient(135deg, #b91c1c 0%, #ef4444 100%)',
    'linear-gradient(135deg, #0f766e 0%, #14b8a6 100%)'
  ]
  const promoSlides = schoolAllDishes.value.slice(0, 3).map((d, i) => ({
    id: 'dish-' + d.id,
    type: 'promo',
    tag: promoTags[i] || '校园精选美食',
    title: d.name,
    desc: `🏪 ${d.stall_name} · ${d.canteen_name} · 点击查看菜品详情 ›`,
    image: d.image_url,
    bg: promoBgs[i % promoBgs.length],
    dish: d
  }))
  return [noticeSlide, ...promoSlides]
})
const currentBanner = computed(() => webBanners.value[bannerIdx.value % webBanners.value.length] || null)

const webStalls = computed(() => {
  const cMap = {}
  canteens.value.forEach(c => { cMap[Number(c.id)] = c })
  const sMap = {}
  schoolAllDishes.value.forEach(d => {
    const cid = Number(d.canteen_id)
    const stallName = (d.stall_name || '校园美食档口').trim()
    const key = `${cid}__${stallName}`
    const c = cMap[cid] || {}
    if (!sMap[key]) {
      const cleanName = stallName.replace(/^[0-9A-Za-z]+F[-—\s]*/i, '') || stallName
      sMap[key] = {
        key,
        canteenId: cid,
        stallName,
        shopBadge: cleanName.slice(0, 2),
        shopColor: SHOP_COLORS[Object.keys(sMap).length % SHOP_COLORS.length],
        canteenName: d.canteen_name || c.name || '本校食堂',
        rating: c.rating || '4.9',
        avg_delivery_min: c.avg_delivery_min || 20,
        delivery_fee: c.delivery_fee != null ? c.delivery_fee : 2,
        stallImageUrl: d.stall_image_url || d.image_url || '/prod-api/uploads/window_01.jpg',
        dishes: [],
        totalSales: 0
      }
    }
    if (!sMap[key].stallImageUrl && d.stall_image_url) sMap[key].stallImageUrl = d.stall_image_url
    sMap[key].dishes.push(d)
    sMap[key].totalSales += Number(d.monthly_sales || 100)
  })
  return Object.values(sMap).map(s => ({ ...s, previewDishes: s.dishes.slice(0, 3) }))
})

const filteredWebStalls = computed(() => {
  let list = [...webStalls.value]
  if (stallCanteenFilter.value > 0) {
    list = list.filter(s => Number(s.canteenId) === Number(stallCanteenFilter.value))
  }
  const kw = stallKeyword.value.trim().toLowerCase()
  if (kw) {
    list = list.filter(s =>
      s.stallName.toLowerCase().includes(kw) ||
      s.canteenName.toLowerCase().includes(kw) ||
      s.dishes.some(d => (d.name || '').toLowerCase().includes(kw))
    )
  }
  if (stallSortBy.value === 'sales') list.sort((a, b) => b.totalSales - a.totalSales)
  else if (stallSortBy.value === 'speed') list.sort((a, b) => Number(a.avg_delivery_min) - Number(b.avg_delivery_min))
  else if (stallSortBy.value === 'fee') list.sort((a, b) => Number(a.delivery_fee) - Number(b.delivery_fee))
  return list
})

const activeStallCategories = computed(() => {
  if (!activeStall.value) return ['全部菜品']
  return ['全部菜品', ...Array.from(new Set(activeStall.value.dishes.map(d => d.category || '招牌美食')))]
})
const activeStallDishes = computed(() => {
  if (!activeStall.value) return []
  if (activeStallCategory.value === '全部菜品') return activeStall.value.dishes
  return activeStall.value.dishes.filter(d => (d.category || '招牌美食') === activeStallCategory.value)
})

function prevWebBanner() {
  const len = webBanners.value.length || 1
  bannerIdx.value = (bannerIdx.value - 1 + len) % len
}
function nextWebBanner() {
  const len = webBanners.value.length || 1
  bannerIdx.value = (bannerIdx.value + 1) % len
}
function handleBannerClick(b) {
  if (b.type === 'notice') {
    studentTab.value = 'myOrders'
    loadOrders()
  } else if (b.dish) {
    openWebDishDetail(b.dish)
  }
}
function openStallsTab() {
  studentTab.value = 'stalls'
  activeStall.value = null
}
function enterWebStall(stall) {
  studentTab.value = 'stalls'
  activeStall.value = stall
  activeStallCategory.value = '全部菜品'
}
function enterStallByDish(d) {
  const found = webStalls.value.find(s => Number(s.canteenId) === Number(d.canteen_id) && s.stallName === (d.stall_name || '').trim())
  if (found) enterWebStall(found)
  else openStallsTab()
}
function togglePickupMode() {
  orderForm.value.deliveryType = orderForm.value.deliveryType === 'PICKUP' ? 'DELIVERY' : 'PICKUP'
  showToast(orderForm.value.deliveryType === 'PICKUP' ? '已切换预约自提（免配送费）' : '已切换校园送餐')
}
function handleQuickNav(key) {
  if (key === 'stalls') openStallsTab()
  else if (key === 'flash') showToast('⚡ 已为您展示今日限时秒杀专区（低至 8.5 折）')
  else if (key === 'hot') { selectedCategory.value = '全部'; loadDishes(); showToast('🔥 已按人气热推排序展示') }
  else if (key === 'light') { selectedCategory.value = '轻食'; loadDishes() }
  else if (key === 'pickup') togglePickupMode()
}
function openWebDishDetail(d) {
  detailDish.value = d
  detailQty.value = 1
}
function addDetailToCart() {
  if (!detailDish.value) return
  for (let i = 0; i < detailQty.value; i++) addToCart(detailDish.value)
  showToast(`已加入购物车：${detailDish.value.name} ×${detailQty.value}`)
  detailDish.value = null
}
async function quickOrderDetail() {
  if (!detailDish.value) return
  try {
    const d = detailDish.value
    const res = await api.createOrder({
      userId: currentUser.value?.id || 2,
      canteenId: d.canteen_id,
      ...orderForm.value,
      items: [{ dishId: d.id, quantity: detailQty.value }]
    })
    detailDish.value = null
    showToast(`下单成功！单号：${res.orderNo}`)
    await loadOrders()
    studentTab.value = 'myOrders'
  } catch (e) { showToast(e.message) }
}

const currentCanteen = computed(() => {
  const targetCid = cart.value[0]?.canteenId || selectedCanteenId.value || filteredCanteens.value[0]?.id
  return canteens.value.find(c => Number(c.id) === Number(targetCid)) || { delivery_fee: 2 }
})
const cartTotal = computed(() => {
  const sum = cart.value.reduce((acc, i) => acc + Number(i.price) * i.quantity, 0)
  const fee = orderForm.value.deliveryType === 'PICKUP' ? 0 : Number(currentCanteen.value.delivery_fee || 0)
  return sum + fee
})

const riderPoolOrders = computed(() => orders.value.filter(o => o.delivery_type !== 'PICKUP' && (o.status === 'PENDING' || o.status === 'PREPARING')))
const riderActiveOrders = computed(() => orders.value.filter(o => o.status === 'DELIVERING'))
const riderDoneOrders = computed(() => orders.value.filter(o => o.status === 'COMPLETED'))

const merchantCanteenId = computed(() => Number(currentUser.value?.canteen_id || 1))
const merchantOrders = computed(() => orders.value.filter(o => Number(o.canteen_id) === merchantCanteenId.value))
const merchantDishes = computed(() => allDishes.value.filter(d => Number(d.canteen_id) === merchantCanteenId.value))
const merchantReviews = computed(() => reviews.value.filter(r => Number(r.canteen_id) === merchantCanteenId.value))

async function loadBase() {
  universities.value = await api.universities()
  canteens.value = await api.canteens()
  if (universities.value.length && !universities.value.some(u => u.id === selectedUniversityId.value)) {
    selectedUniversityId.value = universities.value[0].id
  }
  allDishes.value = await api.dishes()
  riders.value = await api.riders()
  await loadDishes()
  await loadOrders()
  await loadReviews()
  await loadComplaints()
}

// ===== 投诉反馈中心（商家/配送员/管理员可见可处理） & 悬浮 AI 小助手 =====
const showComplaintsModal = ref(false)
const showComplaintForm = ref(false)
const complaints = ref([])
const complaintStatusFilter = ref('ALL')
const complaintForm = ref({ targetType: 'MERCHANT', canteenId: 0, orderNo: '', title: '', content: '' })
const complaintReplyMap = ref({})
const isComplaintHandler = computed(() => ['MERCHANT', 'RIDER', 'ADMIN'].includes(currentUser.value?.role))
const pendingComplaintCount = computed(() => complaints.value.filter(c => c.status === 'PENDING').length)
const filteredComplaints = computed(() => {
  if (complaintStatusFilter.value === 'ALL') return complaints.value
  return complaints.value.filter(c => c.status === complaintStatusFilter.value)
})

async function loadComplaints() {
  if (!currentUser.value) return
  try {
    complaints.value = await api.complaints()
  } catch (e) {}
}
async function openComplaintsModal() {
  showComplaintsModal.value = true
  await loadComplaints()
}
async function submitWebComplaint() {
  if (!complaintForm.value.title.trim() || !complaintForm.value.content.trim()) {
    return showToast('请填写投诉标题与详细说明')
  }
  try {
    await api.createComplaint({
      targetType: complaintForm.value.targetType,
      canteenId: complaintForm.value.canteenId > 0 ? complaintForm.value.canteenId : null,
      orderNo: complaintForm.value.orderNo.trim(),
      title: complaintForm.value.title.trim(),
      content: complaintForm.value.content.trim()
    })
    showToast('投诉已提交，商家/配送员/管理员将尽快处理')
    complaintForm.value = { targetType: 'MERCHANT', canteenId: 0, orderNo: '', title: '', content: '' }
    showComplaintForm.value = false
    await loadComplaints()
  } catch (e) { showToast(e.message) }
}
async function handleWebComplaint(id, status) {
  const reply = (complaintReplyMap.value[id] || '').trim()
  if (status === 'RESOLVED' && !reply) return showToast('请输入处理回复内容')
  try {
    await api.handleComplaint(id, { status, reply })
    showToast(status === 'RESOLVED' ? '已回复并办结该投诉' : '已标记为处理中')
    complaintReplyMap.value[id] = ''
    await loadComplaints()
  } catch (e) { showToast(e.message) }
}

const showAiDrawer = ref(false)
const aiDragging = ref(false)
let aiDragMoved = false

function clampAiPos(x, y) {
  const maxX = Math.max(12, window.innerWidth - 74)
  const maxY = Math.max(12, window.innerHeight - 74)
  return {
    x: Math.min(Math.max(12, x), maxX),
    y: Math.min(Math.max(12, y), maxY)
  }
}

function loadInitialAiPos() {
  try {
    const saved = JSON.parse(localStorage.getItem('campus_ai_fab_pos') || 'null')
    if (saved && typeof saved.x === 'number' && typeof saved.y === 'number') {
      return clampAiPos(saved.x, saved.y)
    }
  } catch (e) {}
  return clampAiPos(window.innerWidth - 88, window.innerHeight - 90)
}

const aiFabPos = ref(loadInitialAiPos())

if (typeof window !== 'undefined') {
  window.addEventListener('resize', () => {
    aiFabPos.value = clampAiPos(aiFabPos.value.x, aiFabPos.value.y)
  })
}

function startAiDrag(e) {
  const pt = e.touches ? e.touches[0] : e
  const startX = pt.clientX
  const startY = pt.clientY
  const origX = aiFabPos.value.x
  const origY = aiFabPos.value.y
  aiDragMoved = false
  aiDragging.value = true

  const onMove = (ev) => {
    const cur = ev.touches ? ev.touches[0] : ev
    const dx = cur.clientX - startX
    const dy = cur.clientY - startY
    if (Math.abs(dx) > 5 || Math.abs(dy) > 5) aiDragMoved = true
    if (aiDragMoved && ev.cancelable) ev.preventDefault()
    aiFabPos.value = clampAiPos(origX + dx, origY + dy)
  }
  const onEnd = () => {
    aiDragging.value = false
    window.removeEventListener('mousemove', onMove)
    window.removeEventListener('mouseup', onEnd)
    window.removeEventListener('touchmove', onMove)
    window.removeEventListener('touchend', onEnd)
    try {
      localStorage.setItem('campus_ai_fab_pos', JSON.stringify(aiFabPos.value))
    } catch (err) {}
  }
  window.addEventListener('mousemove', onMove)
  window.addEventListener('mouseup', onEnd)
  window.addEventListener('touchmove', onMove, { passive: false })
  window.addEventListener('touchend', onEnd)
}

function onAiFabClick() {
  if (aiDragMoved) {
    aiDragMoved = false
    return
  }
  showAiDrawer.value = !showAiDrawer.value
}

const aiDrawerStyle = computed(() => {
  const vw = typeof window !== 'undefined' ? window.innerWidth : 1280
  const vh = typeof window !== 'undefined' ? window.innerHeight : 800
  const dw = Math.min(360, Math.floor(vw * 0.92))
  const dh = Math.min(480, Math.floor(vh * 0.72))
  const fabX = aiFabPos.value.x
  const fabY = aiFabPos.value.y
  // Position drawer neatly near the floating bubble while staying inside viewport
  let left = fabX + 62 - dw
  if (left < 12) left = Math.min(fabX, vw - dw - 12)
  left = Math.max(12, Math.min(left, vw - dw - 12))
  let top = fabY - dh - 14
  if (top < 12) top = Math.min(fabY + 74, vh - dh - 12)
  top = Math.max(12, Math.min(top, vh - dh - 12))
  return {
    position: 'fixed',
    left: left + 'px',
    top: top + 'px',
    width: dw + 'px',
    height: dh + 'px',
    background: '#fff',
    borderRadius: '18px',
    boxShadow: '0 18px 48px rgba(15,23,42,.24)',
    border: '1px solid #e2e8f0',
    zIndex: 190,
    display: 'flex',
    flexDirection: 'column',
    overflow: 'hidden'
  }
})

const aiMessages = ref([
  { role: 'assistant', content: '你好！我是智膳校园 AI 小助手 🤖，可以帮你推荐食堂菜品、查询订单送达时间，或解答餐柜与投诉相关问题。' }
])
const aiInput = ref('')
const aiLoading = ref(false)
async function sendAi() {
  const q = aiInput.value.trim()
  if (!q || aiLoading.value) return
  aiMessages.value.push({ role: 'user', content: q })
  aiInput.value = ''
  aiLoading.value = true
  try {
    const history = aiMessages.value.slice(-8)
    const res = await api.aiChat(q, history)
    aiMessages.value.push({ role: 'assistant', content: res.reply || '抱歉，暂时无法回答，请稍后再试。' })
  } catch (e) {
    aiMessages.value.push({ role: 'assistant', content: 'AI 小助手暂时开小差了：' + e.message })
  } finally {
    aiLoading.value = false
  }
}

async function selectUniversity(uid) {
  selectedUniversityId.value = uid
  selectedCanteenId.value = 0
  activeStall.value = null
  cart.value = []
  await loadDishes()
}

const univSuggestions = ref([])
const univAddressChoices = ref([])
const univSuggestLoading = ref(false)
let univSuggestTimer = null

function onUnivNameInput() {
  const kw = (univForm.value.name || '').trim()
  if (univSuggestTimer) clearTimeout(univSuggestTimer)
  if (!kw) {
    univSuggestions.value = []
    univAddressChoices.value = []
    return
  }
  univSuggestTimer = setTimeout(async () => {
    univSuggestLoading.value = true
    try {
      const list = await api.suggestUniversities(kw)
      univSuggestions.value = list || []
      univAddressChoices.value = (list || []).slice(0, 6)
    } catch (e) {
      univSuggestions.value = []
    } finally {
      univSuggestLoading.value = false
    }
  }, 250)
}

function applyUnivSuggestion(s, keepChoices = false) {
  if (!s) return
  univForm.value.name = s.name || univForm.value.name
  if (s.shortName) univForm.value.shortName = s.shortName
  if (s.city) univForm.value.city = s.city
  if (s.district) univForm.value.district = s.district
  if (s.address) univForm.value.address = s.address
  if (!keepChoices) {
    // 保留同一所学校的多校区地址供切换
    const sameSchool = univSuggestions.value.filter(x => x.name === s.name)
    univAddressChoices.value = sameSchool.length > 1 ? sameSchool : [s]
    univSuggestions.value = []
  }
}

async function addUniversity() {
  if (!univForm.value.name.trim()) return showToast('请输入高校全称')
  try {
    await api.createUniversity(univForm.value)
    showToast(`已成功接入高校：${univForm.value.name}`)
    univForm.value = { name: '', shortName: '', city: '哈尔滨', district: '南岗区', address: '' }
    univSuggestions.value = []
    univAddressChoices.value = []
    await loadAdminData()
  } catch (e) { showToast(e.message) }
}

async function addCanteen() {
  if (!canteenForm.value.name.trim()) return showToast('请输入食堂名称')
  try {
    await api.createCanteen(canteenForm.value)
    showToast(`已成功接入食堂：${canteenForm.value.name}`)
    canteenForm.value = { universityId: canteenForm.value.universityId, name: '', location: '', openHours: '06:30-21:30', deliveryFee: 2, avgDeliveryMin: 20, description: '' }
    await loadAdminData()
  } catch (e) { showToast(e.message) }
}

async function selectCanteen(id) { selectedCanteenId.value = id; cart.value = []; await loadDishes() }
async function loadDishes() {
  const params = { category: selectedCategory.value, keyword: keyword.value }
  if (selectedCanteenId.value && Number(selectedCanteenId.value) > 0) params.canteenId = selectedCanteenId.value
  const res = await api.dishes(params)
  // 管理员预览切换高校时按当前所选高校过滤
  const cids = schoolCanteenIds.value
  dishes.value = cids.size ? res.filter(d => cids.has(Number(d.canteen_id))) : res
}
async function loadOrders() { orders.value = await api.orders() }
async function loadReviews() { reviews.value = await api.reviews() }
async function loadHealth() { health.value = await api.health() }
async function loadReports() { aiReports.value = await api.aiReports() }
const editingAdminUser = ref(null)
const adminEditForm = ref({ nickname: '', role: 'STUDENT', universityId: 0, studentNo: '', phone: '', dormAddress: '', shopName: '', newPassword: '' })

async function loadAdminUsers() {
  try {
    adminUsers.value = await api.adminUsers()
  } catch (e) {
    showToast(e.message)
  }
}
function openAdminEditUser(u) {
  editingAdminUser.value = u
  adminEditForm.value = {
    nickname: u.nickname || '',
    role: u.role || 'STUDENT',
    universityId: u.university_id ? Number(u.university_id) : 0,
    studentNo: u.student_no || '',
    phone: u.phone || '',
    dormAddress: u.dorm_address || '',
    shopName: u.shop_name || '',
    newPassword: ''
  }
}
async function saveAdminEditUser() {
  if (!editingAdminUser.value) return
  try {
    await api.adminUpdateUser(editingAdminUser.value.id, adminEditForm.value)
    showToast(`已保存 ${adminEditForm.value.nickname} 的信息`)
    editingAdminUser.value = null
    await loadAdminUsers()
  } catch (e) {
    showToast(e.message)
  }
}
async function removeAdminUser(u) {
  if (!confirm(`确定要删除用户「${u.nickname}（@${u.username}）」吗？此操作不可撤销。`)) return
  try {
    await api.adminDeleteUser(u.id)
    showToast(`已删除用户 ${u.nickname}`)
    await loadAdminUsers()
    stats.value = await api.dashboardStats()
  } catch (e) {
    showToast(e.message)
  }
}
// ===== 管理员数据分析大屏（ECharts 双轴柱折图 + 食堂均价对比柱图 + 菜品分类环形图） =====
const analyticsFilter = ref({ analysisType: 'price', universityId: 0, canteenId: 0, timeRange: 'all' })
const analyticsData = ref(null)
const analyticsLoading = ref(false)
const mainChartRef = ref(null)
const compareChartRef = ref(null)
const donutChartRef = ref(null)
let mainChartInst = null
let compareChartInst = null
let donutChartInst = null

const analyticsCanteenOptions = computed(() => {
  const uid = Number(analyticsFilter.value.universityId || 0)
  if (!uid) return canteens.value
  return canteens.value.filter(c => Number(c.university_id) === uid)
})

async function openAdminAnalytics() {
  adminTab.value = 'analytics'
  await nextTick()
  await runAdminAnalytics()
}

async function runAdminAnalytics() {
  analyticsLoading.value = true
  try {
    const params = {
      analysisType: analyticsFilter.value.analysisType,
      timeRange: analyticsFilter.value.timeRange
    }
    if (Number(analyticsFilter.value.universityId) > 0) params.universityId = analyticsFilter.value.universityId
    if (Number(analyticsFilter.value.canteenId) > 0) params.canteenId = analyticsFilter.value.canteenId
    analyticsData.value = await api.adminAnalytics(params)
    await nextTick()
    renderAnalyticsCharts()
  } catch (e) {
    showToast(e.message)
  } finally {
    analyticsLoading.value = false
  }
}

function renderAnalyticsCharts() {
  const data = analyticsData.value
  if (!data) return

  // 1. 主图：柱状 + 占比折线双轴图（对标绿系清新配色）
  if (mainChartRef.value) {
    if (mainChartInst) mainChartInst.dispose()
    mainChartInst = echarts.init(mainChartRef.value)
    const labels = (data.mainChart || []).map(x => x.label)
    const counts = (data.mainChart || []).map(x => Number(x.count || 0))
    const percents = (data.mainChart || []).map(x => Number(x.percent || 0))
    mainChartInst.setOption({
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      legend: { top: 4, data: [data.mainMetricName || '数量', '占比(%)'] },
      grid: { left: 48, right: 52, top: 44, bottom: 32 },
      xAxis: { type: 'category', data: labels, axisLine: { lineStyle: { color: '#cbd5e1' } }, axisLabel: { color: '#334155', fontSize: 12 } },
      yAxis: [
        { type: 'value', name: data.mainMetricName || '数量', splitLine: { lineStyle: { color: '#f1f5f9' } }, axisLabel: { color: '#64748b' } },
        { type: 'value', name: '占比(%)', min: 0, max: 100, splitLine: { show: false }, axisLabel: { color: '#64748b', formatter: '{value}%' } }
      ],
      series: [
        {
          name: data.mainMetricName || '数量',
          type: 'bar',
          barMaxWidth: 78,
          itemStyle: { color: '#00a86b', borderRadius: [6, 6, 0, 0] },
          data: counts
        },
        {
          name: '占比(%)',
          type: 'line',
          yAxisIndex: 1,
          smooth: false,
          symbol: 'circle',
          symbolSize: 8,
          itemStyle: { color: '#84cc16', borderColor: '#ffffff', borderWidth: 2 },
          lineStyle: { color: '#84cc16', width: 2.5 },
          data: percents
        }
      ]
    })
  }

  // 2. 左下图：食堂菜品均价对比（多彩绿/青/黄/橙柱状图）
  if (compareChartRef.value) {
    if (compareChartInst) compareChartInst.dispose()
    compareChartInst = echarts.init(compareChartRef.value)
    const palette = ['#00a86b', '#10b981', '#84cc16', '#f59e0b', '#059669', '#22c55e', '#eab308', '#14b8a6']
    const rows = data.canteenComparison || []
    compareChartInst.setOption({
      tooltip: {
        trigger: 'axis',
        axisPointer: { type: 'shadow' },
        formatter: (params) => {
          const p = params[0]
          const r = rows[p.dataIndex] || {}
          return `<b>${r.canteenName || p.name}</b><br/>菜品均价：¥${r.avgPrice || 0}<br/>在售菜品：${r.dishCount || 0} 道<br/>订单数：${r.orderCount || 0} 单<br/>营收：¥${r.revenue || 0}`
        }
      },
      grid: { left: 46, right: 16, top: 28, bottom: 52 },
      xAxis: {
        type: 'category',
        data: rows.map(r => (r.canteenName || '').length > 7 ? r.canteenName.slice(0, 7) + '…' : r.canteenName),
        axisLine: { lineStyle: { color: '#cbd5e1' } },
        axisLabel: { color: '#475569', fontSize: 11, rotate: rows.length > 6 ? 24 : 0 }
      },
      yAxis: { type: 'value', name: '均价(元)', splitLine: { lineStyle: { color: '#f1f5f9' } }, axisLabel: { color: '#64748b' } },
      series: [{
        type: 'bar',
        barMaxWidth: 30,
        data: rows.map((r, i) => ({
          value: Number(r.avgPrice || 0),
          itemStyle: { color: palette[i % palette.length], borderRadius: [6, 6, 0, 0] }
        }))
      }]
    })
  }

  // 3. 右下图：菜品分类分布环形图
  if (donutChartRef.value) {
    if (donutChartInst) donutChartInst.dispose()
    donutChartInst = echarts.init(donutChartRef.value)
    const donutColors = ['#00a86b', '#22c58b', '#84cc16', '#f59e0b', '#0d9488', '#38bdf8', '#fb923c']
    donutChartInst.setOption({
      tooltip: { trigger: 'item', formatter: '{b}：{c} 道 ({d}%)' },
      legend: { bottom: 0, type: 'scroll', textStyle: { fontSize: 12, color: '#475569' } },
      color: donutColors,
      series: [{
        name: '菜品分类',
        type: 'pie',
        radius: ['46%', '74%'],
        center: ['50%', '44%'],
        avoidLabelOverlap: true,
        itemStyle: { borderRadius: 8, borderColor: '#ffffff', borderWidth: 3 },
        label: { show: false },
        emphasis: { label: { show: true, fontSize: 14, fontWeight: 'bold' } },
        data: (data.categoryDist || []).map(x => ({ name: x.name, value: Number(x.value || 0) }))
      }]
    })
  }
}

async function loadAdminData() {
  stats.value = await api.dashboardStats()
  await loadBase()
  await loadAdminUsers()
  await loadHealth()
  await loadReports()
  if (adminTab.value === 'analytics') {
    await nextTick()
    await runAdminAnalytics()
  }
}

function addToCart(d) {
  const unitPrice = Number(d.displayPrice || d.price)
  const f = cart.value.find(i => i.dishId === d.id)
  if (f) f.quantity++; else cart.value.push({ dishId: d.id, canteenId: d.canteen_id, name: d.name, price: unitPrice, quantity: 1 })
}
function changeQty(item, delta) { item.quantity += delta; if (item.quantity <= 0) cart.value = cart.value.filter(i => i.dishId !== item.dishId) }

async function submitOrder() {
  try {
    const targetCanteenId = cart.value[0]?.canteenId || (selectedCanteenId.value > 0 ? selectedCanteenId.value : filteredCanteens.value[0]?.id)
    const res = await api.createOrder({
      userId: currentUser.value?.id || 2,
      canteenId: targetCanteenId,
      ...orderForm.value,
      items: cart.value.map(i => ({ dishId: i.dishId, quantity: i.quantity }))
    })
    cart.value = []
    showToast(`下单成功！单号：${res.orderNo}`)
    await loadOrders()
    studentTab.value = 'myOrders'
  } catch (e) { showToast(e.message) }
}

async function riderAccept(orderId) {
  const rid = currentUser.value?.rider_id || 1
  await setStatus(orderId, 'DELIVERING', rid)
}

async function handleUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const res = await api.uploadFile(file)
    reviewForm.value.imageUrl = res.url
    showToast(`图片上传成功 (${res.storage})`)
  } catch (err) { showToast(err.message) }
}

const editingReviewId = ref(null)
const editReviewForm = ref({ rating: 5, tasteScore: 5, deliveryScore: 5, content: '' })

function canManageReview(r) {
  if (!currentUser.value) return false
  return currentUser.value.role === 'ADMIN' || Number(r.user_id) === Number(currentUser.value.id)
}

function startEditReview(r) {
  editingReviewId.value = r.id
  editReviewForm.value = {
    rating: Number(r.rating || 5),
    tasteScore: Number(r.taste_score || r.rating || 5),
    deliveryScore: Number(r.delivery_score || r.rating || 5),
    content: r.content || ''
  }
}

async function saveEditReview(id) {
  try {
    await api.updateReview(id, editReviewForm.value)
    editingReviewId.value = null
    showToast('评论修改成功！')
    await loadReviews()
    canteens.value = await api.canteens()
  } catch (e) { showToast(e.message) }
}

async function removeReview(id) {
  if (!window.confirm('确定要删除这条评论吗？')) return
  try {
    await api.deleteReview(id)
    showToast('评论已删除')
    await loadReviews()
    canteens.value = await api.canteens()
  } catch (e) { showToast(e.message) }
}

async function submitReview() {
  try {
    await api.createReview({ ...reviewForm.value, userId: currentUser.value?.id || 2, userNickname: currentUser.value?.nickname || '校园同学' })
    reviewForm.value.content = ''; reviewForm.value.imageUrl = ''
    showToast('点评发布成功！')
    await loadReviews()
    canteens.value = await api.canteens()
  } catch (e) { showToast(e.message) }
}

async function sendChat() {
  const q = chatInput.value.trim(); if (!q) return
  chatMessages.value.push({ role: 'user', text: q }); chatInput.value = ''; chatLoading.value = true
  try {
    const res = await api.aiChat(q, chatHistory.value)
    chatMessages.value.push({ role: 'bot', text: res.response })
    if (res.history) chatHistory.value = res.history
  } catch (e) { chatMessages.value.push({ role: 'bot', text: 'AI 客服暂时忙碌：' + e.message }) }
  finally { chatLoading.value = false }
}

async function setStatus(orderId, status, riderId) {
  try {
    await api.updateOrderStatus(orderId, { status, riderId: riderId || null })
    showToast('订单状态已更新')
    await loadOrders()
    if (activeRole.value === 'ADMIN') stats.value = await api.dashboardStats()
  } catch (e) { showToast(e.message) }
}

async function handleDishImageUpload(e) {
  const file = e.target.files?.[0]
  if (!file) return
  try {
    const res = await api.uploadFile(file)
    dishForm.value.imageUrl = res.url
    showToast(`菜品图片上传成功 (${res.storage})`)
  } catch (err) { showToast(err.message) }
}

async function addDish() {
  if (!dishForm.value.name || !dishForm.value.name.trim()) return showToast('请填写菜品名称')
  if (!dishForm.value.category || !dishForm.value.category.trim()) return showToast('请填写菜品分类')
  try {
    const payload = { ...dishForm.value }
    payload.category = dishForm.value.category.trim()
    const cn = (dishForm.value.canteenName || '').trim()
    if (cn) {
      const matched = canteens.value.find(c => c.name === cn)
      if (matched) {
        payload.canteenId = matched.id
        payload.canteenName = ''
      } else {
        payload.canteenName = cn
      }
    } else if (activeRole.value === 'MERCHANT') {
      payload.canteenId = merchantCanteenId.value
    }
    const created = await api.createDish(payload)
    dishForm.value.name = ''; dishForm.value.description = ''; dishForm.value.imageUrl = ''
    showToast('菜品上架成功')
    // Refresh canteens so any newly created custom canteen appears immediately
    const cList = await api.canteens(selectedUniversityId.value || currentUser.value?.university_id)
    if (Array.isArray(cList) && cList.length) canteens.value = cList
    if (created && created.canteenId && activeRole.value === 'MERCHANT') {
      merchantCanteenId.value = Number(created.canteenId)
    }
    allDishes.value = await api.dishes()
    await loadDishes()
  } catch (e) { showToast(e.message) }
}

async function removeDish(id) { await api.deleteDish(id); showToast('已下架菜品'); allDishes.value = await api.dishes() }
async function sendReply(id) {
  const reply = (replyInputs.value[id] || '').trim(); if (!reply) return showToast('请输入回复内容')
  try {
    await api.replyReview(id, reply); showToast('回复已保存'); await loadReviews()
  } catch (e) { showToast(e.message) }
}
async function runAiReport() { try { await api.generateAiReport(); showToast('AI 运营报告已生成'); await loadReports() } catch (e) { showToast(e.message) } }

let bannerTimer = null
let noticeTimer = null
let cdTimer = null

onMounted(async () => {
  bannerTimer = setInterval(() => { nextWebBanner() }, 5000)
  noticeTimer = setInterval(() => { noticeIdx.value = (noticeIdx.value + 1) % webAnnouncements.length }, 3000)
  cdTimer = setInterval(() => {
    if (remainSec.value <= 0) remainSec.value = 7200
    remainSec.value -= 1
    countdown.value = {
      h: String(Math.floor(remainSec.value / 3600)).padStart(2, '0'),
      m: String(Math.floor((remainSec.value % 3600) / 60)).padStart(2, '0'),
      s: String(remainSec.value % 60).padStart(2, '0')
    }
  }, 1000)

  try {
    universities.value = await api.universities()
    canteens.value = await api.canteens()
    if (universities.value.length) {
      regForm.value.universityId = universities.value[0].id
      onRegUniversityChange()
    }
  } catch {}
  const token = localStorage.getItem('campus_token')
  if (token) {
    try {
      const user = await api.me()
      await setLoggedInUser(user)
    } catch {
      localStorage.removeItem('campus_token')
    }
  }
})

onUnmounted(() => {
  if (bannerTimer) clearInterval(bannerTimer)
  if (noticeTimer) clearInterval(noticeTimer)
  if (cdTimer) clearInterval(cdTimer)
})
</script>
