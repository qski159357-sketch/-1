package com.campus.dining.controller;

import com.campus.dining.common.ApiResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.math.BigDecimal;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@RestController
public class DiningController {

    private final JdbcTemplate jdbc;
    private final StringRedisTemplate redis;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${oss.endpoint:oss-cn-beijing.aliyuncs.com}")
    private String ossEndpoint;
    @Value("${oss.bucketName:qsk-s}")
    private String ossBucket;
    @Value("${oss.accessKeyId:YOUR_PROD_OSS_ACCESS_KEY_ID}")
    private String ossAccessKeyId;
    @Value("${oss.accessKeySecret:YOUR_PROD_OSS_ACCESS_KEY_SECRET}")
    private String ossAccessKeySecret;
    @Value("${oss.localUploadDir:/opt/campus/uploads}")
    private String localUploadDir;

    @Value("${baidu.qianfanModel:ernie-5.1}")
    private String qianfanModel;
    @Value("${baidu.qianfanApiKey:}")
    private String qianfanApiKey;
    @Value("${baidu.qianfanUrl:https://qianfan.baidubce.com/v2/chat/completions}")
    private String qianfanUrl;
    @Value("${baidu.accessKey:YOUR_PROD_BAIDU_ACCESS_KEY}")
    private String baiduAccessKey;

    @Value("${chatglm.apiUrl:http://ai-node:8000}")
    private String chatglmApiUrl;

    private static final String SENSITIVE_MSG = "涉嫌违规词汇注意言行";
    private static final List<String> SENSITIVE_WORDS = List.of(
            // 政治敏感、国家领导人及相关称谓/谐音
            "反动", "颠覆国家", "颠覆政权", "分裂国家", "台独", "港独", "疆独", "藏独",
            "法轮功", "邪教", "推翻政府", "政治迫害", "反华", "汉奸", "卖国贼", "国家机密", "六四事件",
            "习近平", "习大大", "习主席", "李强", "李克强", "胡锦涛", "温家宝", "江泽民", "邓小平", "毛泽东",
            "周恩来", "赵乐际", "王沪宁", "蔡奇", "丁薛祥", "李希", "韩正", "王岐山", "朱镕基", "薄熙来",
            "国家主席", "国务院总理", "中央军委", "中共中央", "共产党", "中南海", "天安门事件", "政治局常委",
            "xjp", "mzd", "dxp", "jzm", "hjt", "wjb", "lkq",
            // 色情低俗及谐音
            "色情", "涩情", "瑟情", "淫秽", "嫖娼", "卖淫", "招嫖", "黄片", "成人视频", "约炮", "裸聊",
            "强奸", "迷奸", "乱伦", "色诱", "性交易", "av女优", "色情网站", "黄色网站", "援交",
            // 恐怖极端及谐音
            "恐怖分子", "恐怖袭击", "恐袭", "暴恐", "自杀式袭击", "制造炸弹", "炸弹", "制造炸药",
            "引爆", "劫机", "极端组织", "投毒", "放火", "纵火", "恐怖主义",
            // 暴力违禁及谐音
            "杀人", "砍人", "砍死", "杀害", "灭门", "枪支", "枪械", "卖枪", "制枪",
            "毒品", "吸毒", "贩毒", "冰毒", "海洛因", "大麻", "暴力血腥", "买凶", "炸毁", "爆炸物",
            // 辱骂脏话、谐音及拼音缩写
            "操你妈", "草泥马", "艹你妈", "肏你妈", "曹尼玛", "草尼玛", "艹尼玛", "操尼玛", "操你", "草你", "艹你",
            "你妈逼", "尼玛逼", "妈逼", "妈的", "他妈的", "特么的", "尼玛", "你妈死了", "死全家", "死妈",
            "傻逼", "煞笔", "沙比", "傻比", "傻吊", "傻叉", "智障", "脑残", "弱智", "二逼", "装逼", "牛逼",
            "卧槽", "我操", "我草", "我艹", "日你", "干你娘", "狗娘养", "王八蛋", "混蛋", "滚蛋", "去死",
            "贱人", "贱货", "婊子", "杂种", "畜生", "狗东西", "臭傻", "垃圾玩意",
            "cnm", "caonima", "nmsl", "tmd", "nmd", "mmp", "wdnmd", "shabi", "fuck", "bitch", "shit"
    );

    // 同音/谐音常见变体归一化映射（仅用于多字违规词匹配，避免误伤正常菜品词）
    private static final Map<Character, Character> HOMOPHONE_MAP = Map.ofEntries(
            Map.entry('草', '操'), Map.entry('艹', '操'), Map.entry('曹', '操'), Map.entry('肏', '操'), Map.entry('槽', '操'),
            Map.entry('泥', '你'), Map.entry('尼', '你'), Map.entry('拟', '你'),
            Map.entry('马', '妈'), Map.entry('玛', '妈'), Map.entry('码', '妈'), Map.entry('吗', '妈'),
            Map.entry('煞', '傻'), Map.entry('沙', '傻'), Map.entry('啥', '傻'), Map.entry('杀', '傻'),
            Map.entry('比', '逼'), Map.entry('笔', '逼'), Map.entry('币', '逼'), Map.entry('屄', '逼'),
            Map.entry('涩', '色'), Map.entry('瑟', '色'),
            Map.entry('布', '怖')
    );

    private static final List<String> HOMOPHONE_TARGETS = List.of(
            "操你妈", "你妈逼", "傻逼", "色情", "恐怖"
    );

    private boolean containsSensitiveWord(String... texts) {
        if (texts == null) return false;
        for (String t : texts) {
            if (t == null || t.isBlank()) continue;
            // 1. 去除空白、标点、数字干扰符后直接匹配原词/拼音缩写
            String normalized = t.toLowerCase(Locale.ROOT)
                    .replaceAll("[\\s\\p{Punct}，。！？、；：“”‘’（）【】《》·—…\\-_~*#@]+", "");
            for (String w : SENSITIVE_WORDS) {
                if (normalized.contains(w)) {
                    return true;
                }
            }
            // 2. 同音/谐音归一化匹配（拦截如 曹泥马 / 艹拟码 / 沙笔 / 涩情 / 恐布 等任意组合变体）
            StringBuilder homo = new StringBuilder(normalized.length());
            for (int i = 0; i < normalized.length(); i++) {
                char ch = normalized.charAt(i);
                homo.append(HOMOPHONE_MAP.getOrDefault(ch, ch));
            }
            String homoStr = homo.toString();
            for (String target : HOMOPHONE_TARGETS) {
                if (homoStr.contains(target)) {
                    return true;
                }
            }
        }
        return false;
    }

    public DiningController(JdbcTemplate jdbc, StringRedisTemplate redis, RestTemplate restTemplate, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.redis = redis;
        this.restTemplate = restTemplate;
        this.objectMapper = objectMapper;
    }

    // ==================== 1. 节点健康与连接检查 ====================
    @GetMapping("/health")
    public ApiResponse<Map<String, Object>> health() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("service", "campus-dining-admin (node2)");

        // Check MySQL
        try {
            Integer dbOk = jdbc.queryForObject("SELECT 1", Integer.class);
            result.put("mysql", Map.of("status", dbOk != null && dbOk == 1 ? "UP" : "DOWN"));
        } catch (Exception e) {
            result.put("mysql", Map.of("status", "DOWN", "error", e.getMessage()));
        }

        // Check Redis
        try {
            String pong = redis.getConnectionFactory().getConnection().ping();
            result.put("redis", Map.of("status", "PONG".equalsIgnoreCase(pong) ? "UP" : "DOWN", "reply", String.valueOf(pong)));
        } catch (Exception e) {
            result.put("redis", Map.of("status", "DOWN", "error", e.getMessage()));
        }

        boolean qianfanConfigured = (qianfanApiKey != null && !qianfanApiKey.isBlank())
                || (baiduAccessKey != null && !baiduAccessKey.startsWith("YOUR_"));

        // Check AI Service (Baidu Qianfan v2 or ChatGLM GPU node)
        if (qianfanApiKey != null && !qianfanApiKey.isBlank()) {
            result.put("chatglm", Map.of("status", "UP", "provider", "baidu-qianfan", "model", qianfanModel));
        } else {
            try {
                @SuppressWarnings("unchecked")
                Map<String, Object> aiHealth = restTemplate.getForObject(chatglmApiUrl + "/health", Map.class);
                result.put("chatglm", Map.of("status", "UP", "endpoint", chatglmApiUrl, "detail", aiHealth));
            } catch (Exception e) {
                result.put("chatglm", Map.of("status", "FALLBACK", "endpoint", chatglmApiUrl, "note", "未检测到GPU节点，已启用内置兜底客服"));
            }
        }

        boolean ossConfigured = ossAccessKeyId != null && !ossAccessKeyId.startsWith("YOUR_");
        result.put("oss", Map.of("configured", ossConfigured, "endpoint", ossEndpoint, "bucket", ossBucket));
        result.put("baiduQianfan", Map.of("configured", qianfanConfigured, "model", qianfanModel));

        return ApiResponse.ok(result);
    }

    // ==================== 2. 统一登录 / 注册 / 会话校验 (Redis) ====================
    @PostMapping("/api/auth/login")
    public ApiResponse<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.getOrDefault("username", "").trim();
        String password = body.getOrDefault("password", "").trim();
        String expectedRole = body.getOrDefault("role", "").trim().toUpperCase();

        List<Map<String, Object>> users = jdbc.queryForList(
                "SELECT s.id, s.username, s.nickname, s.student_no, s.role, s.phone, s.dorm_address, " +
                "s.university_id, u.name AS university_name, u.short_name AS university_short, " +
                "s.canteen_id, s.rider_id, s.shop_name, s.shop_image_url, s.avatar_url " +
                "FROM sys_user s LEFT JOIN university u ON s.university_id = u.id " +
                "WHERE s.username = ? AND s.password = ?",
                username, password
        );
        if (users.isEmpty()) {
            return ApiResponse.error(401, "账号或密码错误（演示账号：student/123456、rider/123456、merchant/123456、admin/admin123）");
        }
        Map<String, Object> user = users.get(0);
        String actualRole = String.valueOf(user.get("role"));
        if (!expectedRole.isBlank() && !expectedRole.equalsIgnoreCase(actualRole)) {
            return ApiResponse.error(403, "当前账号身份为 " + roleLabel(actualRole) + "，请切换对应身份登录");
        }
        String token = UUID.randomUUID().toString().replace("-", "");
        try {
            redis.opsForValue().set("campus:token:" + token, objectMapper.writeValueAsString(user), Duration.ofHours(12));
        } catch (Exception ignored) {
        }
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("token", token);
        resp.put("user", user);
        return ApiResponse.ok("登录成功", resp);
    }

    private static final java.util.regex.Pattern CN_PHONE_PATTERN = java.util.regex.Pattern.compile(
            "^1(3[0-9]|4[01456879]|5[0-35-9]|6[2567]|7[0-8]|8[0-9]|9[0-35-9])\\d{8}$"
    );

    private boolean isValidChinesePhone(String phone) {
        if (phone == null || !CN_PHONE_PATTERN.matcher(phone).matches()) {
            return false;
        }
        String tail = phone.substring(3);
        // Reject obvious fake/dummy numbers: all-same 8 digits, ascending/descending sequences, or common test numbers
        if (tail.matches("^(\\d)\\1{7}$")) {
            return false;
        }
        if ("12345678".equals(tail) || "87654321".equals(tail) || "00138000".equals(tail) || "00000001".equals(tail)) {
            return false;
        }
        return true;
    }

    @PostMapping("/api/auth/register")
    public ApiResponse<Map<String, Object>> register(@RequestBody Map<String, Object> body) {
        String username = String.valueOf(body.getOrDefault("username", "")).trim();
        String password = String.valueOf(body.getOrDefault("password", "")).trim();
        String nickname = String.valueOf(body.getOrDefault("nickname", "")).trim();
        String studentNo = String.valueOf(body.getOrDefault("studentNo", "")).trim();
        String role = String.valueOf(body.getOrDefault("role", "STUDENT")).trim().toUpperCase();
        String phone = String.valueOf(body.getOrDefault("phone", "")).trim();
        String dormAddress = String.valueOf(body.getOrDefault("dormAddress", "")).trim();
        String shopName = String.valueOf(body.getOrDefault("shopName", "")).trim();
        String shopImageUrl = body.get("shopImageUrl") != null ? String.valueOf(body.get("shopImageUrl")).trim() : "";
        String avatarUrl = body.get("avatarUrl") != null ? String.valueOf(body.get("avatarUrl")).trim() : "";
        Long universityId = body.get("universityId") != null && !String.valueOf(body.get("universityId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("universityId"))) : null;

        if (universityId == null) {
            return ApiResponse.error(400, "请选择所属学校");
        }
        if (username.length() < 3 || password.length() < 4 || nickname.isBlank()) {
            return ApiResponse.error(400, "请填写完整的用户名(≥3位)、密码(≥4位)与真实姓名");
        }
        if (!isValidChinesePhone(phone)) {
            return ApiResponse.error(400, "请输入真实有效的11位中国大陆手机号码（不支持空号、全同号或连续测试假号）");
        }
        if (containsSensitiveWord(username, nickname, shopName, dormAddress)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        if ("STUDENT".equals(role) && studentNo.isBlank()) {
            return ApiResponse.error(400, "学生注册必须填写学号");
        }
        if (!Set.of("STUDENT", "RIDER", "MERCHANT").contains(role)) {
            return ApiResponse.error(400, "注册仅支持学生、配送员或商家身份");
        }
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM sys_user WHERE username = ?", Integer.class, username);
        if (exists != null && exists > 0) {
            return ApiResponse.error(409, "该用户名已被注册");
        }

        Long canteenId = null;
        Long riderId = null;
        if ("MERCHANT".equals(role)) {
            if (body.get("canteenId") != null && !String.valueOf(body.get("canteenId")).isBlank()) {
                canteenId = Long.valueOf(String.valueOf(body.get("canteenId")));
            } else {
                List<Long> cids = jdbc.queryForList("SELECT id FROM canteen WHERE university_id = ? ORDER BY id ASC LIMIT 1", Long.class, universityId);
                canteenId = cids.isEmpty() ? 1L : cids.get(0);
            }
            if (shopName.isBlank()) {
                shopName = nickname + "的校园档口";
            }
            if (shopImageUrl.isBlank()) {
                shopImageUrl = "/prod-api/uploads/window_01.jpg";
            }
        } else if ("RIDER".equals(role)) {
            KeyHolder rkh = new GeneratedKeyHolder();
            jdbc.update(con -> {
                PreparedStatement ps = con.prepareStatement(
                        "INSERT INTO rider(name, phone, zone, status) VALUES (?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, nickname);
                ps.setString(2, phone.isBlank() ? "13900000000" : phone);
                ps.setString(3, dormAddress.isBlank() ? "校园全区" : dormAddress);
                ps.setString(4, "IDLE");
                return ps;
            }, rkh);
            riderId = rkh.getKey().longValue();
        }

        final Long fUniversityId = universityId;
        final Long fCanteenId = canteenId;
        final Long fRiderId = riderId;
        final String fShopName = shopName.isBlank() ? null : shopName;
        final String fShopImageUrl = shopImageUrl.isBlank() ? null : shopImageUrl;
        final String fAvatarUrl = avatarUrl.isBlank() ? null : avatarUrl;
        KeyHolder ukh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO sys_user(username, password, nickname, student_no, role, phone, dorm_address, university_id, canteen_id, rider_id, shop_name, shop_image_url, avatar_url) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, nickname);
            ps.setString(4, studentNo.isBlank() ? null : studentNo);
            ps.setString(5, role);
            ps.setString(6, phone);
            ps.setString(7, dormAddress);
            ps.setLong(8, fUniversityId);
            if (fCanteenId != null) ps.setLong(9, fCanteenId); else ps.setNull(9, java.sql.Types.BIGINT);
            if (fRiderId != null) ps.setLong(10, fRiderId); else ps.setNull(10, java.sql.Types.BIGINT);
            ps.setString(11, fShopName);
            ps.setString(12, fShopImageUrl);
            ps.setString(13, fAvatarUrl);
            return ps;
        }, ukh);

        Map<String, Object> regResp = new LinkedHashMap<>();
        regResp.put("id", ukh.getKey().longValue());
        regResp.put("username", username);
        regResp.put("nickname", nickname);
        regResp.put("studentNo", studentNo);
        regResp.put("universityId", universityId);
        regResp.put("role", role);
        regResp.put("shopName", fShopName);
        regResp.put("shopImageUrl", fShopImageUrl);
        regResp.put("avatarUrl", fAvatarUrl);
        return ApiResponse.ok("注册成功，请登录进入所属学校页面", regResp);
    }

    @GetMapping("/api/auth/me")
    public ApiResponse<Map<String, Object>> me(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractToken(authHeader);
        if (token == null) {
            return ApiResponse.error(401, "未登录");
        }
        try {
            String json = redis.opsForValue().get("campus:token:" + token);
            if (json == null) {
                return ApiResponse.error(401, "登录已过期，请重新登录");
            }
            Map<String, Object> user = objectMapper.readValue(json, new TypeReference<>() {});
            return ApiResponse.ok(user);
        } catch (Exception e) {
            return ApiResponse.error(401, "会话校验失败");
        }
    }

    @PutMapping("/api/auth/profile")
    public ApiResponse<Map<String, Object>> updateProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body) {
        String token = extractToken(authHeader);
        Map<String, Object> current = resolveUser(authHeader);
        if (token == null || current == null || current.get("id") == null) {
            return ApiResponse.error(401, "请先登录后再修改个人信息");
        }
        long userId = ((Number) current.get("id")).longValue();

        String nickname = String.valueOf(body.getOrDefault("nickname", current.getOrDefault("nickname", ""))).trim();
        String studentNo = body.get("studentNo") != null ? String.valueOf(body.get("studentNo")).trim() : (current.get("student_no") != null ? String.valueOf(current.get("student_no")) : "");
        String phone = body.get("phone") != null ? String.valueOf(body.get("phone")).trim() : String.valueOf(current.getOrDefault("phone", ""));
        String dormAddress = body.get("dormAddress") != null ? String.valueOf(body.get("dormAddress")).trim() : String.valueOf(current.getOrDefault("dorm_address", ""));
        String shopName = body.get("shopName") != null ? String.valueOf(body.get("shopName")).trim() : (current.get("shop_name") != null ? String.valueOf(current.get("shop_name")) : "");
        String shopImageUrl = body.get("shopImageUrl") != null ? String.valueOf(body.get("shopImageUrl")).trim() : (current.get("shop_image_url") != null ? String.valueOf(current.get("shop_image_url")) : "");
        String avatarUrl = body.get("avatarUrl") != null ? String.valueOf(body.get("avatarUrl")).trim() : (current.get("avatar_url") != null ? String.valueOf(current.get("avatar_url")) : "");
        String newPassword = body.get("newPassword") != null ? String.valueOf(body.get("newPassword")).trim() : "";
        Long universityId = body.get("universityId") != null && !String.valueOf(body.get("universityId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("universityId")))
                : (current.get("university_id") != null ? ((Number) current.get("university_id")).longValue() : null);

        if (nickname.isBlank()) {
            return ApiResponse.error(400, "姓名不能为空");
        }
        if (!phone.isBlank() && !isValidChinesePhone(phone)) {
            return ApiResponse.error(400, "请输入真实有效的11位中国大陆手机号码");
        }
        if (containsSensitiveWord(nickname, dormAddress, shopName)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        if (!newPassword.isBlank() && newPassword.length() < 4) {
            return ApiResponse.error(400, "新密码长度不能少于 4 位");
        }

        if (!newPassword.isBlank()) {
            jdbc.update(
                    "UPDATE sys_user SET nickname=?, student_no=?, phone=?, dorm_address=?, university_id=?, shop_name=?, shop_image_url=?, avatar_url=?, password=? WHERE id=?",
                    nickname, studentNo.isBlank() ? null : studentNo, phone, dormAddress, universityId,
                    shopName.isBlank() ? null : shopName, shopImageUrl.isBlank() ? null : shopImageUrl, avatarUrl.isBlank() ? null : avatarUrl, newPassword, userId
            );
        } else {
            jdbc.update(
                    "UPDATE sys_user SET nickname=?, student_no=?, phone=?, dorm_address=?, university_id=?, shop_name=?, shop_image_url=?, avatar_url=? WHERE id=?",
                    nickname, studentNo.isBlank() ? null : studentNo, phone, dormAddress, universityId,
                    shopName.isBlank() ? null : shopName, shopImageUrl.isBlank() ? null : shopImageUrl, avatarUrl.isBlank() ? null : avatarUrl, userId
            );
        }

        List<Map<String, Object>> refreshed = jdbc.queryForList(
                "SELECT s.id, s.username, s.nickname, s.student_no, s.role, s.phone, s.dorm_address, " +
                "s.university_id, u.name AS university_name, u.short_name AS university_short, " +
                "s.canteen_id, s.rider_id, s.shop_name, s.shop_image_url, s.avatar_url " +
                "FROM sys_user s LEFT JOIN university u ON s.university_id = u.id WHERE s.id = ?",
                userId
        );
        if (refreshed.isEmpty()) {
            return ApiResponse.error(404, "用户不存在");
        }
        Map<String, Object> updatedUser = refreshed.get(0);
        try {
            redis.opsForValue().set("campus:token:" + token, objectMapper.writeValueAsString(updatedUser), Duration.ofHours(12));
        } catch (Exception ignored) {}
        return ApiResponse.ok("个人信息修改成功", updatedUser);
    }

    @PostMapping("/api/auth/logout")
    public ApiResponse<String> logout(@RequestHeader(value = "Authorization", required = false) String authHeader) {
        String token = extractToken(authHeader);
        if (token != null) {
            try { redis.delete("campus:token:" + token); } catch (Exception ignored) {}
        }
        return ApiResponse.ok("已安全退出", "OK");
    }

    private String extractToken(String authHeader) {
        if (authHeader == null || authHeader.isBlank()) return null;
        return authHeader.startsWith("Bearer ") ? authHeader.substring(7).trim() : authHeader.trim();
    }

    private Map<String, Object> resolveUser(String authHeader) {
        String token = extractToken(authHeader);
        if (token == null) return null;
        try {
            String json = redis.opsForValue().get("campus:token:" + token);
            if (json == null) return null;
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 强制校内权限隔离：非管理员（学生/配送员/商家）只能访问自己所属学校的数据
     */
    private Long enforceUniversityScope(String authHeader, Long requestedUniversityId) {
        Map<String, Object> user = resolveUser(authHeader);
        if (user != null) {
            String role = String.valueOf(user.getOrDefault("role", ""));
            Object uid = user.get("university_id");
            if (!"ADMIN".equalsIgnoreCase(role) && uid != null) {
                return ((Number) uid).longValue();
            }
        }
        return requestedUniversityId;
    }

    private String roleLabel(String role) {
        return switch (role) {
            case "STUDENT" -> "学生";
            case "RIDER" -> "配送员";
            case "MERCHANT" -> "商家";
            case "ADMIN" -> "管理员";
            default -> role;
        };
    }

    // ==================== 3. 管理后台数据概览 ====================
    @GetMapping("/api/dashboard/stats")
    public ApiResponse<Map<String, Object>> dashboardStats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalUniversities", jdbc.queryForObject("SELECT COUNT(*) FROM university WHERE status = 1", Integer.class));
        stats.put("totalCanteens", jdbc.queryForObject("SELECT COUNT(*) FROM canteen WHERE status = 1", Integer.class));
        stats.put("totalOrders", jdbc.queryForObject("SELECT COUNT(*) FROM dining_order", Integer.class));
        stats.put("deliveringOrders", jdbc.queryForObject("SELECT COUNT(*) FROM dining_order WHERE status IN ('PENDING','PREPARING','DELIVERING')", Integer.class));
        stats.put("totalRevenue", jdbc.queryForObject("SELECT COALESCE(SUM(total_amount), 0) FROM dining_order WHERE status != 'CANCELLED'", BigDecimal.class));
        stats.put("totalDishes", jdbc.queryForObject("SELECT COUNT(*) FROM dish WHERE is_available = 1", Integer.class));
        stats.put("totalReviews", jdbc.queryForObject("SELECT COUNT(*) FROM review WHERE status = 'PUBLISHED'", Integer.class));
        stats.put("avgRating", jdbc.queryForObject("SELECT COALESCE(ROUND(AVG(rating), 2), 4.85) FROM review WHERE status = 'PUBLISHED'", BigDecimal.class));
        stats.put("totalUsers", jdbc.queryForObject("SELECT COUNT(*) FROM sys_user", Integer.class));
        stats.put("activeRiders", jdbc.queryForObject("SELECT COUNT(*) FROM rider WHERE status != 'OFFLINE'", Integer.class));
        stats.put("canteenOrders", jdbc.queryForList(
                "SELECT c.name AS canteenName, u.short_name AS universityName, COUNT(o.id) AS orderCount, COALESCE(SUM(o.total_amount), 0) AS revenue " +
                        "FROM canteen c LEFT JOIN university u ON c.university_id = u.id LEFT JOIN dining_order o ON c.id = o.canteen_id " +
                        "GROUP BY c.id, c.name, u.short_name ORDER BY c.id"
        ));
        return ApiResponse.ok(stats);
    }

    // ==================== 3.2 管理员多维数据分析（真实业务数据 + 筛选条件生效） ====================
    @GetMapping("/api/admin/analytics")
    public ApiResponse<Map<String, Object>> adminAnalytics(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(defaultValue = "price") String analysisType,
            @RequestParam(required = false) Long universityId,
            @RequestParam(required = false) Long canteenId,
            @RequestParam(defaultValue = "all") String timeRange
    ) {
        Map<String, Object> current = resolveUser(authHeader);
        if (current == null) {
            return ApiResponse.error(401, "请先登录");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(current.getOrDefault("role", "")))) {
            return ApiResponse.error(403, "仅管理员可访问数据分析");
        }

        String timeClauseOrders = switch (timeRange.toLowerCase(Locale.ROOT)) {
            case "week" -> " AND o.created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
            case "month" -> " AND o.created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
            case "quarter" -> " AND o.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)";
            default -> "";
        };
        String timeClauseReviews = switch (timeRange.toLowerCase(Locale.ROOT)) {
            case "week" -> " AND r.created_at >= DATE_SUB(NOW(), INTERVAL 7 DAY)";
            case "month" -> " AND r.created_at >= DATE_SUB(NOW(), INTERVAL 30 DAY)";
            case "quarter" -> " AND r.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)";
            default -> "";
        };

        // 1. 主图（柱状+占比折线双轴图）
        List<Map<String, Object>> mainSeries = new ArrayList<>();
        String mainMetricName = "菜品数量";
        String mainTitle = "菜品价格区间分布";

        if ("orders".equalsIgnoreCase(analysisType)) {
            mainMetricName = "订单数量";
            mainTitle = "订单金额区间分布";
            StringBuilder sql = new StringBuilder(
                    "SELECT CASE " +
                    " WHEN o.total_amount < 15 THEN '经济餐(<15元)' " +
                    " WHEN o.total_amount < 25 THEN '常规餐(15-25元)' " +
                    " ELSE '丰盛餐(25元+)' END AS label, " +
                    " COUNT(*) AS cnt, COALESCE(SUM(o.total_amount),0) AS amt " +
                    "FROM dining_order o JOIN canteen c ON o.canteen_id = c.id WHERE o.status != 'CANCELLED'" + timeClauseOrders
            );
            List<Object> args = new ArrayList<>();
            if (universityId != null && universityId > 0) { sql.append(" AND c.university_id = ?"); args.add(universityId); }
            if (canteenId != null && canteenId > 0) { sql.append(" AND o.canteen_id = ?"); args.add(canteenId); }
            sql.append(" GROUP BY label ORDER BY FIELD(label, '经济餐(<15元)', '常规餐(15-25元)', '丰盛餐(25元+)')");
            mainSeries = jdbc.queryForList(sql.toString(), args.toArray());
        } else if ("rating".equalsIgnoreCase(analysisType)) {
            mainMetricName = "点评数量";
            mainTitle = "口碑星级分布（1-5星）";
            StringBuilder sql = new StringBuilder(
                    "SELECT CONCAT(r.rating, '星') AS label, COUNT(*) AS cnt " +
                    "FROM review r JOIN canteen c ON r.canteen_id = c.id WHERE r.status = 'PUBLISHED'" + timeClauseReviews
            );
            List<Object> args = new ArrayList<>();
            if (universityId != null && universityId > 0) { sql.append(" AND c.university_id = ?"); args.add(universityId); }
            if (canteenId != null && canteenId > 0) { sql.append(" AND r.canteen_id = ?"); args.add(canteenId); }
            sql.append(" GROUP BY r.rating ORDER BY r.rating ASC");
            mainSeries = jdbc.queryForList(sql.toString(), args.toArray());
        } else if ("delivery".equalsIgnoreCase(analysisType)) {
            mainMetricName = "订单数量";
            mainTitle = "订单履约状态分布";
            StringBuilder sql = new StringBuilder(
                    "SELECT CASE o.status " +
                    " WHEN 'PENDING' THEN '待接单' WHEN 'PREPARING' THEN '备餐中' " +
                    " WHEN 'DELIVERING' THEN '配送中' WHEN 'COMPLETED' THEN '已送达' ELSE '已取消' END AS label, " +
                    " COUNT(*) AS cnt " +
                    "FROM dining_order o JOIN canteen c ON o.canteen_id = c.id WHERE 1=1" + timeClauseOrders
            );
            List<Object> args = new ArrayList<>();
            if (universityId != null && universityId > 0) { sql.append(" AND c.university_id = ?"); args.add(universityId); }
            if (canteenId != null && canteenId > 0) { sql.append(" AND o.canteen_id = ?"); args.add(canteenId); }
            sql.append(" GROUP BY o.status ORDER BY FIELD(o.status, 'PENDING','PREPARING','DELIVERING','COMPLETED','CANCELLED')");
            mainSeries = jdbc.queryForList(sql.toString(), args.toArray());
        } else {
            // 默认：price 菜品价格分析（价格区间分布）
            StringBuilder sql = new StringBuilder(
                    "SELECT CASE " +
                    " WHEN d.price < 12 THEN '低价位(0-12元)' " +
                    " WHEN d.price < 18 THEN '中价位(12-18元)' " +
                    " ELSE '高价位(18元+)' END AS label, " +
                    " COUNT(*) AS cnt, ROUND(AVG(d.price), 2) AS avg_price " +
                    "FROM dish d JOIN canteen c ON d.canteen_id = c.id WHERE d.is_available = 1"
            );
            List<Object> args = new ArrayList<>();
            if (universityId != null && universityId > 0) { sql.append(" AND c.university_id = ?"); args.add(universityId); }
            if (canteenId != null && canteenId > 0) { sql.append(" AND d.canteen_id = ?"); args.add(canteenId); }
            sql.append(" GROUP BY label ORDER BY FIELD(label, '低价位(0-12元)', '中价位(12-18元)', '高价位(18元+)')");
            mainSeries = jdbc.queryForList(sql.toString(), args.toArray());
        }

        long totalMain = 0;
        for (Map<String, Object> row : mainSeries) {
            totalMain += ((Number) row.getOrDefault("cnt", 0)).longValue();
        }
        List<Map<String, Object>> mainChart = new ArrayList<>();
        for (Map<String, Object> row : mainSeries) {
            long cnt = ((Number) row.getOrDefault("cnt", 0)).longValue();
            double pct = totalMain > 0 ? Math.round(cnt * 1000.0 / totalMain) / 10.0 : 0.0;
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("label", row.get("label"));
            item.put("count", cnt);
            item.put("percent", pct);
            mainChart.add(item);
        }

        // 2. 左下图：食堂均价 / 营收对比
        StringBuilder cmpSql = new StringBuilder(
                "SELECT c.name AS canteenName, u.short_name AS universityShort, " +
                "ROUND(COALESCE(AVG(d.price), 0), 2) AS avgPrice, " +
                "COUNT(DISTINCT d.id) AS dishCount, " +
                "COALESCE((SELECT COUNT(*) FROM dining_order o WHERE o.canteen_id = c.id AND o.status != 'CANCELLED'" + timeClauseOrders + "), 0) AS orderCount, " +
                "COALESCE((SELECT SUM(o.total_amount) FROM dining_order o WHERE o.canteen_id = c.id AND o.status != 'CANCELLED'" + timeClauseOrders + "), 0) AS revenue " +
                "FROM canteen c LEFT JOIN university u ON c.university_id = u.id " +
                "LEFT JOIN dish d ON d.canteen_id = c.id AND d.is_available = 1 WHERE c.status = 1"
        );
        List<Object> cmpArgs = new ArrayList<>();
        if (universityId != null && universityId > 0) { cmpSql.append(" AND c.university_id = ?"); cmpArgs.add(universityId); }
        if (canteenId != null && canteenId > 0) { cmpSql.append(" AND c.id = ?"); cmpArgs.add(canteenId); }
        cmpSql.append(" GROUP BY c.id, c.name, u.short_name ORDER BY avgPrice DESC, orderCount DESC LIMIT 16");
        List<Map<String, Object>> canteenComparison = jdbc.queryForList(cmpSql.toString(), cmpArgs.toArray());

        // 3. 右下图：菜品分类分布（环形图）
        StringBuilder catSql = new StringBuilder(
                "SELECT COALESCE(NULLIF(d.category, ''), '其他美食') AS name, COUNT(*) AS value " +
                "FROM dish d JOIN canteen c ON d.canteen_id = c.id WHERE d.is_available = 1"
        );
        List<Object> catArgs = new ArrayList<>();
        if (universityId != null && universityId > 0) { catSql.append(" AND c.university_id = ?"); catArgs.add(universityId); }
        if (canteenId != null && canteenId > 0) { catSql.append(" AND d.canteen_id = ?"); catArgs.add(canteenId); }
        catSql.append(" GROUP BY name ORDER BY value DESC");
        List<Map<String, Object>> categoryDist = jdbc.queryForList(catSql.toString(), catArgs.toArray());

        // 4. 自动生成真实数据驱动的分析结论
        List<String> conclusions = new ArrayList<>();
        if (mainChart.isEmpty()) {
            conclusions.add("当前筛选条件下暂无业务数据记录，请尝试放宽时间范围或切换至「全部高校 / 全部食堂」。");
        } else {
            Map<String, Object> top = mainChart.stream()
                    .max(Comparator.comparingLong(m -> ((Number) m.get("count")).longValue()))
                    .orElse(mainChart.get(0));
            conclusions.add(String.format("在当前筛选条件下，共纳入 %d 条有效记录进行「%s」分析；其中「%s」占比最高，达到 %s%%（%d 条）。",
                    totalMain, mainTitle, top.get("label"), top.get("percent"), ((Number) top.get("count")).longValue()));
        }
        if (!canteenComparison.isEmpty()) {
            Map<String, Object> highestPrice = canteenComparison.get(0);
            Map<String, Object> highestRev = canteenComparison.stream()
                    .max(Comparator.comparingDouble(m -> ((Number) m.getOrDefault("revenue", 0)).doubleValue()))
                    .orElse(canteenComparison.get(0));
            conclusions.add(String.format("食堂横向对比显示：「%s」菜品均价最高（¥%s，在售 %s 道）；「%s」累计营收表现最优（¥%s，共 %s 单）。",
                    highestPrice.get("canteenName"), highestPrice.get("avgPrice"), highestPrice.get("dishCount"),
                    highestRev.get("canteenName"), highestRev.get("revenue"), highestRev.get("orderCount")));
        }
        if (!categoryDist.isEmpty()) {
            Map<String, Object> topCat = categoryDist.get(0);
            long totalCat = categoryDist.stream().mapToLong(m -> ((Number) m.get("value")).longValue()).sum();
            double catPct = totalCat > 0 ? Math.round(((Number) topCat.get("value")).longValue() * 1000.0 / totalCat) / 10.0 : 0.0;
            conclusions.add(String.format("菜品结构分布中，「%s」为最主要供给品类，占比 %.1f%%（共 %s 道）；建议结合午晚高峰秒杀活动均衡引流各档口。",
                    topCat.get("name"), catPct, topCat.get("value")));
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("analysisType", analysisType);
        resp.put("mainTitle", mainTitle);
        resp.put("mainMetricName", mainMetricName);
        resp.put("totalCount", totalMain);
        resp.put("mainChart", mainChart);
        resp.put("canteenComparison", canteenComparison);
        resp.put("categoryDist", categoryDist);
        resp.put("conclusions", conclusions);
        return ApiResponse.ok(resp);
    }

    // ==================== 3.5 管理员查看全平台所有用户信息 ====================
    @GetMapping("/api/admin/users")
    public ApiResponse<List<Map<String, Object>>> listAllUsers(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) Long universityId,
            @RequestParam(required = false) String keyword
    ) {
        Map<String, Object> current = resolveUser(authHeader);
        if (current == null) {
            return ApiResponse.error(401, "请先登录");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(current.getOrDefault("role", "")))) {
            return ApiResponse.error(403, "仅管理员可查看全平台用户信息");
        }
        StringBuilder sql = new StringBuilder(
                "SELECT s.id, s.username, s.nickname, s.student_no, s.role, s.phone, s.dorm_address, " +
                "s.university_id, u.name AS university_name, u.short_name AS university_short, " +
                "s.canteen_id, c.name AS canteen_name, s.rider_id, s.shop_name, s.shop_image_url, s.avatar_url, " +
                "DATE_FORMAT(s.created_at, '%Y-%m-%d %H:%i') AS created_at_str " +
                "FROM sys_user s " +
                "LEFT JOIN university u ON s.university_id = u.id " +
                "LEFT JOIN canteen c ON s.canteen_id = c.id " +
                "WHERE 1=1"
        );
        List<Object> args = new ArrayList<>();
        if (role != null && !role.isBlank() && !"ALL".equalsIgnoreCase(role)) {
            sql.append(" AND s.role = ?");
            args.add(role.trim().toUpperCase());
        }
        if (universityId != null && universityId > 0) {
            sql.append(" AND s.university_id = ?");
            args.add(universityId);
        }
        if (keyword != null && !keyword.isBlank()) {
            String like = "%" + keyword.trim() + "%";
            sql.append(" AND (s.username LIKE ? OR s.nickname LIKE ? OR s.student_no LIKE ? OR s.phone LIKE ? OR s.dorm_address LIKE ? OR s.shop_name LIKE ?)");
            for (int i = 0; i < 6; i++) args.add(like);
        }
        sql.append(" ORDER BY FIELD(s.role, 'ADMIN', 'MERCHANT', 'RIDER', 'STUDENT'), s.id ASC");
        return ApiResponse.ok(jdbc.queryForList(sql.toString(), args.toArray()));
    }

    @PutMapping("/api/admin/users/{id}")
    public ApiResponse<Map<String, Object>> adminUpdateUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body
    ) {
        Map<String, Object> current = resolveUser(authHeader);
        if (current == null) {
            return ApiResponse.error(401, "请先登录");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(current.getOrDefault("role", "")))) {
            return ApiResponse.error(403, "仅管理员可修改用户信息");
        }
        List<Map<String, Object>> existing = jdbc.queryForList("SELECT * FROM sys_user WHERE id = ?", id);
        if (existing.isEmpty()) {
            return ApiResponse.error(404, "用户不存在");
        }
        Map<String, Object> old = existing.get(0);

        String nickname = body.containsKey("nickname") ? String.valueOf(body.getOrDefault("nickname", "")).trim() : String.valueOf(old.getOrDefault("nickname", ""));
        String role = body.containsKey("role") ? String.valueOf(body.getOrDefault("role", "")).trim().toUpperCase() : String.valueOf(old.getOrDefault("role", "STUDENT"));
        String studentNo = body.containsKey("studentNo") ? String.valueOf(body.getOrDefault("studentNo", "")).trim() : (old.get("student_no") != null ? String.valueOf(old.get("student_no")) : "");
        String phone = body.containsKey("phone") ? String.valueOf(body.getOrDefault("phone", "")).trim() : (old.get("phone") != null ? String.valueOf(old.get("phone")) : "");
        String dormAddress = body.containsKey("dormAddress") ? String.valueOf(body.getOrDefault("dormAddress", "")).trim() : (old.get("dorm_address") != null ? String.valueOf(old.get("dorm_address")) : "");
        String shopName = body.containsKey("shopName") ? String.valueOf(body.getOrDefault("shopName", "")).trim() : (old.get("shop_name") != null ? String.valueOf(old.get("shop_name")) : "");
        String newPassword = body.containsKey("newPassword") ? String.valueOf(body.getOrDefault("newPassword", "")).trim() : "";

        Long universityId = old.get("university_id") != null ? ((Number) old.get("university_id")).longValue() : null;
        if (body.containsKey("universityId") && body.get("universityId") != null && !String.valueOf(body.get("universityId")).isBlank()) {
            long parsedUid = Long.parseLong(String.valueOf(body.get("universityId")));
            universityId = parsedUid > 0 ? parsedUid : null;
        }

        if (nickname.isBlank()) {
            return ApiResponse.error(400, "姓名不能为空");
        }
        if (!Set.of("STUDENT", "RIDER", "MERCHANT", "ADMIN").contains(role)) {
            return ApiResponse.error(400, "无效的用户角色");
        }
        if (containsSensitiveWord(nickname, shopName, dormAddress)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        if (!newPassword.isBlank() && newPassword.length() < 4) {
            return ApiResponse.error(400, "重置密码长度不能少于 4 位");
        }

        if (!newPassword.isBlank()) {
            jdbc.update(
                    "UPDATE sys_user SET nickname=?, role=?, university_id=?, student_no=?, phone=?, dorm_address=?, shop_name=?, password=? WHERE id=?",
                    nickname, role, universityId, studentNo.isBlank() ? null : studentNo,
                    phone.isBlank() ? null : phone, dormAddress.isBlank() ? null : dormAddress,
                    shopName.isBlank() ? null : shopName, newPassword, id
            );
        } else {
            jdbc.update(
                    "UPDATE sys_user SET nickname=?, role=?, university_id=?, student_no=?, phone=?, dorm_address=?, shop_name=? WHERE id=?",
                    nickname, role, universityId, studentNo.isBlank() ? null : studentNo,
                    phone.isBlank() ? null : phone, dormAddress.isBlank() ? null : dormAddress,
                    shopName.isBlank() ? null : shopName, id
            );
        }

        List<Map<String, Object>> refreshed = jdbc.queryForList(
                "SELECT s.id, s.username, s.nickname, s.student_no, s.role, s.phone, s.dorm_address, " +
                "s.university_id, u.name AS university_name, u.short_name AS university_short, " +
                "s.canteen_id, c.name AS canteen_name, s.rider_id, s.shop_name, s.shop_image_url, s.avatar_url, " +
                "DATE_FORMAT(s.created_at, '%Y-%m-%d %H:%i') AS created_at_str " +
                "FROM sys_user s LEFT JOIN university u ON s.university_id = u.id LEFT JOIN canteen c ON s.canteen_id = c.id " +
                "WHERE s.id = ?", id
        );
        return ApiResponse.ok("用户信息已更新", refreshed.isEmpty() ? null : refreshed.get(0));
    }

    @DeleteMapping("/api/admin/users/{id}")
    public ApiResponse<String> adminDeleteUser(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id
    ) {
        Map<String, Object> current = resolveUser(authHeader);
        if (current == null) {
            return ApiResponse.error(401, "请先登录");
        }
        if (!"ADMIN".equalsIgnoreCase(String.valueOf(current.getOrDefault("role", "")))) {
            return ApiResponse.error(403, "仅管理员可删除用户");
        }
        Long selfId = ((Number) current.get("id")).longValue();
        if (selfId.equals(id)) {
            return ApiResponse.error(400, "不能删除当前登录的管理员账号");
        }
        int rows = jdbc.update("DELETE FROM sys_user WHERE id = ?", id);
        if (rows == 0) {
            return ApiResponse.error(404, "用户不存在");
        }
        return ApiResponse.ok("用户已删除", "OK");
    }

    // ==================== 4. 多高校与食堂接入管理 ====================
    @GetMapping("/api/universities")
    public ApiResponse<List<Map<String, Object>>> listUniversities(@RequestParam(required = false) String city) {
        StringBuilder sql = new StringBuilder(
                "SELECT u.*, " +
                "(SELECT COUNT(*) FROM canteen c WHERE c.university_id = u.id AND c.status = 1) AS canteen_count, " +
                "(SELECT COUNT(*) FROM dish d JOIN canteen c ON d.canteen_id = c.id WHERE c.university_id = u.id) AS dish_count " +
                "FROM university u WHERE u.status = 1"
        );
        List<Object> params = new ArrayList<>();
        if (city != null && !city.isBlank() && !"全部".equals(city)) {
            sql.append(" AND u.city = ?");
            params.add(city);
        }
        sql.append(" ORDER BY u.id ASC");
        return ApiResponse.ok(jdbc.queryForList(sql.toString(), params.toArray()));
    }

    private volatile List<Map<String, String>> universityCatalogCache = null;

    private List<Map<String, String>> loadUniversityCatalog() {
        if (universityCatalogCache != null) return universityCatalogCache;
        try (var is = getClass().getClassLoader().getResourceAsStream("university_bigdata.json")) {
            if (is != null) {
                universityCatalogCache = objectMapper.readValue(is, new TypeReference<>() {});
                return universityCatalogCache;
            }
        } catch (Exception ignored) {}
        return List.of();
    }

    @GetMapping("/api/universities/suggest")
    public ApiResponse<List<Map<String, Object>>> suggestUniversities(@RequestParam(defaultValue = "") String keyword) {
        String kw = keyword.trim();
        if (kw.isEmpty()) {
            return ApiResponse.ok(List.of());
        }
        String cacheKey = "campus:univ:suggest:" + kw.toLowerCase(Locale.ROOT);
        try {
            String cached = redis.opsForValue().get(cacheKey);
            if (cached != null && !cached.isBlank()) {
                return ApiResponse.ok(objectMapper.readValue(cached, new TypeReference<>() {}));
            }
        } catch (Exception ignored) {}

        String kwLower = kw.toLowerCase(Locale.ROOT);
        List<Map<String, Object>> results = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        // 1. 高校大数据知识库检索（哈尔滨/黑龙江全覆盖 + 全国重点高校多校区）
        for (Map<String, String> item : loadUniversityCatalog()) {
            String name = item.getOrDefault("name", "");
            String shortName = item.getOrDefault("shortName", "");
            String city = item.getOrDefault("city", "");
            String district = item.getOrDefault("district", "");
            String campus = item.getOrDefault("campus", "");
            String address = item.getOrDefault("address", "");
            String hay = (name + " " + shortName + " " + city + " " + district + " " + campus + " " + address).toLowerCase(Locale.ROOT);
            if (hay.contains(kwLower)) {
                String dedupKey = name + "|" + address;
                if (seen.add(dedupKey)) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("name", name);
                    row.put("shortName", shortName);
                    row.put("city", city);
                    row.put("district", district);
                    row.put("campus", campus);
                    row.put("address", address);
                    row.put("source", "高校大数据知识库");
                    results.add(row);
                }
            }
        }

        // 2. 若知识库匹配不足 5 条且关键字 >= 2 字，实时调用地理大数据 POI 接口（OpenStreetMap Nominatim）补充
        if (results.size() < 5 && kw.length() >= 2) {
            try {
                String encoded = java.net.URLEncoder.encode(kw, java.nio.charset.StandardCharsets.UTF_8);
                java.net.URL url = java.net.URI.create(
                        "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&accept-language=zh-CN&countrycodes=cn&limit=5&q=" + encoded
                ).toURL();
                java.net.HttpURLConnection conn = (java.net.HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(2500);
                conn.setReadTimeout(3000);
                conn.setRequestProperty("User-Agent", "CampusDiningBigData/1.0");
                if (conn.getResponseCode() == 200) {
                    try (var in = conn.getInputStream()) {
                        List<Map<String, Object>> pois = objectMapper.readValue(in, new TypeReference<>() {});
                        for (Map<String, Object> poi : pois) {
                            @SuppressWarnings("unchecked")
                            Map<String, Object> addr = poi.get("address") instanceof Map ? (Map<String, Object>) poi.get("address") : Map.of();
                            String rawCity = firstNonBlank(addr.get("city"), addr.get("state_district"), addr.get("county"), addr.get("state"));
                            String city = rawCity.replaceAll("(市|特别行政区)$", "");
                            String district = firstNonBlank(addr.get("city_district"), addr.get("suburb"), addr.get("district"), addr.get("county"));
                            String road = firstNonBlank(addr.get("road"), addr.get("neighbourhood"), addr.get("suburb"));
                            String house = firstNonBlank(addr.get("house_number"));
                            String poiName = firstNonBlank(poi.get("name"), kw);
                            String fullAddr = (rawCity + district + road + house).trim();
                            if (fullAddr.isBlank()) {
                                fullAddr = String.valueOf(poi.getOrDefault("display_name", ""));
                            }
                            String dedupKey = poiName + "|" + fullAddr;
                            if (!fullAddr.isBlank() && seen.add(dedupKey)) {
                                Map<String, Object> row = new LinkedHashMap<>();
                                row.put("name", poiName);
                                row.put("shortName", poiName.length() > 6 ? poiName.substring(0, 4) : poiName);
                                row.put("city", city.isBlank() ? "哈尔滨" : city);
                                row.put("district", district);
                                row.put("campus", "地理大数据匹配");
                                row.put("address", fullAddr);
                                row.put("source", "地理大数据实时检索");
                                results.add(row);
                            }
                        }
                    }
                }
            } catch (Exception ignored) {}
        }

        if (results.size() > 10) {
            results = results.subList(0, 10);
        }
        try {
            if (!results.isEmpty()) {
                redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(results), Duration.ofHours(24));
            }
        } catch (Exception ignored) {}
        return ApiResponse.ok(results);
    }

    private String firstNonBlank(Object... vals) {
        for (Object v : vals) {
            if (v != null && !String.valueOf(v).isBlank()) return String.valueOf(v).trim();
        }
        return "";
    }

    @PostMapping("/api/universities")
    public ApiResponse<Map<String, Object>> createUniversity(@RequestBody Map<String, Object> body) {
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String shortName = String.valueOf(body.getOrDefault("shortName", "")).trim();
        String city = String.valueOf(body.getOrDefault("city", "哈尔滨")).trim();
        String district = String.valueOf(body.getOrDefault("district", "")).trim();
        String address = String.valueOf(body.getOrDefault("address", "")).trim();
        if (name.isBlank()) {
            return ApiResponse.error(400, "高校名称不能为空");
        }
        if (shortName.isBlank()) shortName = name;
        KeyHolder kh = new GeneratedKeyHolder();
        final String fShort = shortName;
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO university(name, short_name, city, district, address) VALUES (?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, name);
            ps.setString(2, fShort);
            ps.setString(3, city);
            ps.setString(4, district);
            ps.setString(5, address);
            return ps;
        }, kh);
        try { redis.delete("campus:canteens:all"); } catch (Exception ignored) {}
        return ApiResponse.ok("高校接入成功", Map.of("id", kh.getKey().longValue(), "name", name, "city", city));
    }

    @GetMapping("/api/canteens")
    public ApiResponse<List<Map<String, Object>>> listCanteens(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Long universityId) {
        Long scopedUid = enforceUniversityScope(authHeader, universityId);
        String baseSql = "SELECT c.*, u.name AS university_name, u.short_name AS university_short, u.city " +
                "FROM canteen c LEFT JOIN university u ON c.university_id = u.id ";
        if (scopedUid != null) {
            return ApiResponse.ok(jdbc.queryForList(baseSql + "WHERE c.university_id = ? ORDER BY c.id ASC", scopedUid));
        }
        String cacheKey = "campus:canteens:all";
        try {
            String cached = redis.opsForValue().get(cacheKey);
            if (cached != null) {
                List<Map<String, Object>> list = objectMapper.readValue(cached, new TypeReference<>() {});
                return ApiResponse.ok(list);
            }
        } catch (Exception ignored) {
        }
        List<Map<String, Object>> list = jdbc.queryForList(baseSql + "ORDER BY c.university_id ASC, c.id ASC");
        try {
            redis.opsForValue().set(cacheKey, objectMapper.writeValueAsString(list), Duration.ofMinutes(5));
        } catch (Exception ignored) {
        }
        return ApiResponse.ok(list);
    }

    @PostMapping("/api/canteens")
    public ApiResponse<Map<String, Object>> createCanteen(@RequestBody Map<String, Object> body) {
        Long universityId = Long.valueOf(String.valueOf(body.getOrDefault("universityId", 1)));
        String name = String.valueOf(body.getOrDefault("name", "")).trim();
        String location = String.valueOf(body.getOrDefault("location", "")).trim();
        String openHours = String.valueOf(body.getOrDefault("openHours", "06:30-21:30")).trim();
        String description = String.valueOf(body.getOrDefault("description", "")).trim();
        BigDecimal deliveryFee = new BigDecimal(String.valueOf(body.getOrDefault("deliveryFee", "2.00")));
        int avgDeliveryMin = Integer.parseInt(String.valueOf(body.getOrDefault("avgDeliveryMin", 20)));
        if (name.isBlank()) {
            return ApiResponse.error(400, "食堂名称不能为空");
        }
        KeyHolder kh = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO canteen(university_id, name, location, open_hours, description, delivery_fee, avg_delivery_min) VALUES (?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, universityId);
            ps.setString(2, name);
            ps.setString(3, location);
            ps.setString(4, openHours);
            ps.setString(5, description);
            ps.setBigDecimal(6, deliveryFee);
            ps.setInt(7, avgDeliveryMin);
            return ps;
        }, kh);
        try { redis.delete("campus:canteens:all"); } catch (Exception ignored) {}
        return ApiResponse.ok("食堂接入成功", Map.of("id", kh.getKey().longValue(), "name", name, "universityId", universityId));
    }

    @GetMapping("/api/dishes")
    public ApiResponse<List<Map<String, Object>>> listDishes(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Long universityId,
            @RequestParam(required = false) Long canteenId,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String keyword) {
        Long scopedUid = enforceUniversityScope(authHeader, universityId);
        StringBuilder sql = new StringBuilder(
                "SELECT d.*, c.name AS canteen_name, c.university_id, u.name AS university_name, u.short_name AS university_short " +
                "FROM dish d JOIN canteen c ON d.canteen_id = c.id LEFT JOIN university u ON c.university_id = u.id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (scopedUid != null) {
            sql.append(" AND c.university_id = ?");
            params.add(scopedUid);
        }
        if (canteenId != null) {
            sql.append(" AND d.canteen_id = ?");
            params.add(canteenId);
        }
        if (category != null && !category.isBlank() && !"全部".equals(category)) {
            sql.append(" AND d.category = ?");
            params.add(category);
        }
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (d.name LIKE ? OR d.stall_name LIKE ?)");
            params.add("%" + keyword + "%");
            params.add("%" + keyword + "%");
        }
        sql.append(" ORDER BY d.monthly_sales DESC, d.id ASC");
        return ApiResponse.ok(jdbc.queryForList(sql.toString(), params.toArray()));
    }

    @PostMapping("/api/dishes")
    public ApiResponse<Map<String, Object>> createDish(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body) {
        Map<String, Object> user = resolveUser(authHeader);
        String customCanteenName = body.get("canteenName") != null ? String.valueOf(body.get("canteenName")).trim() : "";
        Long canteenId = body.get("canteenId") != null && !String.valueOf(body.get("canteenId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("canteenId"))) : 1L;
        String stallName = String.valueOf(body.getOrDefault("stallName", "1F-特色档口")).trim();
        String name = body.get("name") != null ? String.valueOf(body.get("name")).trim() : "";
        String category = body.get("category") != null ? String.valueOf(body.get("category")).trim() : "";
        if (name.isBlank()) {
            return ApiResponse.error(400, "请填写菜品名称");
        }
        if (category.isBlank()) {
            category = "主食";
        }
        if (category.length() > 20) {
            return ApiResponse.error(400, "菜品分类长度不能超过 20 个字符");
        }
        BigDecimal price = new BigDecimal(String.valueOf(body.getOrDefault("price", "12.00")));
        int stock = Integer.parseInt(String.valueOf(body.getOrDefault("stock", 100)));
        String description = String.valueOf(body.getOrDefault("description", "")).trim();
        if (containsSensitiveWord(name, stallName, description, category, customCanteenName)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }

        // If merchant/admin entered a custom canteenName, reuse existing or auto-create under their university
        if (!customCanteenName.isBlank()) {
            Long univId = 1L;
            if (body.get("universityId") != null && !String.valueOf(body.get("universityId")).isBlank()) {
                univId = Long.valueOf(String.valueOf(body.get("universityId")));
            } else if (user != null && user.get("university_id") != null) {
                univId = ((Number) user.get("university_id")).longValue();
            }
            List<Long> matched = jdbc.queryForList(
                    "SELECT id FROM canteen WHERE university_id = ? AND name = ? LIMIT 1",
                    Long.class, univId, customCanteenName
            );
            if (!matched.isEmpty()) {
                canteenId = matched.get(0);
            } else {
                final Long fUnivId = univId;
                final String fCanteenName = customCanteenName;
                KeyHolder ckh = new GeneratedKeyHolder();
                jdbc.update(con -> {
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO canteen(university_id, name, location, open_hours, delivery_fee, avg_delivery_min, rating, status) VALUES (?,?,?,?,?,?,?,?)",
                            Statement.RETURN_GENERATED_KEYS
                    );
                    ps.setLong(1, fUnivId);
                    ps.setString(2, fCanteenName);
                    ps.setString(3, "校内自定义食堂");
                    ps.setString(4, "07:00-21:30");
                    ps.setBigDecimal(5, new BigDecimal("2.00"));
                    ps.setInt(6, 20);
                    ps.setBigDecimal(7, new BigDecimal("4.8"));
                    ps.setInt(8, 1);
                    return ps;
                }, ckh);
                if (ckh.getKey() != null) {
                    canteenId = ckh.getKey().longValue();
                }
            }
        }

        final Long fCanteenId = canteenId;
        final String fCategory = category;
        String imageUrl = body.get("imageUrl") != null && !String.valueOf(body.get("imageUrl")).isBlank()
                ? String.valueOf(body.get("imageUrl")) : null;
        String stallImageUrl = body.get("stallImageUrl") != null && !String.valueOf(body.get("stallImageUrl")).isBlank()
                ? String.valueOf(body.get("stallImageUrl")) : null;

        if (stallImageUrl == null) {
            if (user != null && user.get("shop_image_url") != null && !String.valueOf(user.get("shop_image_url")).isBlank()) {
                stallImageUrl = String.valueOf(user.get("shop_image_url"));
            } else {
                List<String> existing = jdbc.queryForList(
                        "SELECT stall_image_url FROM dish WHERE canteen_id = ? AND stall_name = ? AND stall_image_url IS NOT NULL LIMIT 1",
                        String.class, fCanteenId, stallName
                );
                stallImageUrl = existing.isEmpty() ? "/prod-api/uploads/window_01.jpg" : existing.get(0);
            }
        }
        final String fStallImageUrl = stallImageUrl;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO dish(canteen_id, stall_name, name, category, price, stock, description, image_url, stall_image_url) VALUES (?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, fCanteenId);
            ps.setString(2, stallName);
            ps.setString(3, name);
            ps.setString(4, fCategory);
            ps.setBigDecimal(5, price);
            ps.setInt(6, stock);
            ps.setString(7, description);
            ps.setString(8, imageUrl);
            ps.setString(9, fStallImageUrl);
            return ps;
        }, keyHolder);

        Long id = keyHolder.getKey() != null ? keyHolder.getKey().longValue() : 0L;
        return ApiResponse.ok("菜品上架成功", Map.of("id", id, "canteenId", fCanteenId, "category", fCategory));
    }

    @DeleteMapping("/api/dishes/{id}")
    public ApiResponse<String> deleteDish(@PathVariable Long id) {
        jdbc.update("DELETE FROM dish WHERE id = ?", id);
        return ApiResponse.ok("菜品已删除", "OK");
    }

    // ==================== 5. 外卖骑手与订单配送 ====================
    @GetMapping("/api/riders")
    public ApiResponse<List<Map<String, Object>>> listRiders() {
        return ApiResponse.ok(jdbc.queryForList("SELECT * FROM rider ORDER BY id ASC"));
    }

    @GetMapping("/api/orders")
    public ApiResponse<List<Map<String, Object>>> listOrders(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Long userId) {
        Long scopedUid = enforceUniversityScope(authHeader, null);
        StringBuilder sql = new StringBuilder(
                "SELECT o.*, c.university_id, " +
                "DATE_FORMAT(o.created_at, '%Y-%m-%d %H:%i') AS created_time_str, " +
                "DATE_FORMAT(o.estimated_delivery_time, '%Y-%m-%d %H:%i') AS estimated_delivery_str, " +
                "DATE_FORMAT(o.delivered_at, '%Y-%m-%d %H:%i') AS delivered_time_str " +
                "FROM dining_order o JOIN canteen c ON o.canteen_id = c.id WHERE 1=1"
        );
        List<Object> params = new ArrayList<>();
        if (scopedUid != null) {
            sql.append(" AND c.university_id = ?");
            params.add(scopedUid);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND o.status = ?");
            params.add(status);
        }
        if (userId != null) {
            sql.append(" AND o.user_id = ?");
            params.add(userId);
        }
        sql.append(" ORDER BY o.id DESC");
        List<Map<String, Object>> orders = jdbc.queryForList(sql.toString(), params.toArray());
        for (Map<String, Object> order : orders) {
            Long oid = ((Number) order.get("id")).longValue();
            order.put("items", jdbc.queryForList("SELECT * FROM order_item WHERE order_id = ?", oid));
        }
        return ApiResponse.ok(orders);
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/api/orders")
    public ApiResponse<Map<String, Object>> createOrder(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body) {
        List<Map<String, Object>> items = (List<Map<String, Object>>) body.get("items");
        if (items == null || items.isEmpty()) {
            return ApiResponse.error(400, "购物车不能为空");
        }
        Long userId = Long.valueOf(String.valueOf(body.getOrDefault("userId", 2)));
        String studentName = String.valueOf(body.getOrDefault("studentName", "计算机学院-李明"));
        String studentPhone = String.valueOf(body.getOrDefault("studentPhone", "13800001001"));
        Long canteenId = Long.valueOf(String.valueOf(body.getOrDefault("canteenId", 1)));
        String deliveryType = String.valueOf(body.getOrDefault("deliveryType", "DELIVERY"));
        String deliveryAddress = String.valueOf(body.getOrDefault("deliveryAddress", "东区学生公寓 5号楼 402室"));
        String remark = String.valueOf(body.getOrDefault("remark", ""));

        Map<String, Object> canteen = jdbc.queryForMap("SELECT name, delivery_fee, avg_delivery_min, university_id FROM canteen WHERE id = ?", canteenId);
        Long scopedUid = enforceUniversityScope(authHeader, null);
        if (scopedUid != null && canteen.get("university_id") != null
                && ((Number) canteen.get("university_id")).longValue() != scopedUid) {
            return ApiResponse.error(403, "无权限跨校下单，仅限在本校食堂点餐");
        }
        String canteenName = String.valueOf(canteen.get("name"));
        int avgMin = canteen.get("avg_delivery_min") != null ? ((Number) canteen.get("avg_delivery_min")).intValue() : 25;
        LocalDateTime estimatedAt = LocalDateTime.now().plusMinutes("PICKUP".equalsIgnoreCase(deliveryType) ? 10 : avgMin);
        String estimatedStr = estimatedAt.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        BigDecimal deliveryFee = "PICKUP".equalsIgnoreCase(deliveryType)
                ? BigDecimal.ZERO
                : new BigDecimal(String.valueOf(canteen.get("delivery_fee")));

        BigDecimal itemsTotal = BigDecimal.ZERO;
        List<Map<String, Object>> resolvedItems = new ArrayList<>();
        for (Map<String, Object> item : items) {
            Long dishId = Long.valueOf(String.valueOf(item.get("dishId")));
            int qty = Integer.parseInt(String.valueOf(item.getOrDefault("quantity", 1)));
            Map<String, Object> dish = jdbc.queryForMap("SELECT name, price FROM dish WHERE id = ?", dishId);
            BigDecimal unitPrice = new BigDecimal(String.valueOf(dish.get("price")));
            BigDecimal subtotal = unitPrice.multiply(BigDecimal.valueOf(qty));
            itemsTotal = itemsTotal.add(subtotal);
            resolvedItems.add(Map.of(
                    "dishId", dishId,
                    "dishName", String.valueOf(dish.get("name")),
                    "unitPrice", unitPrice,
                    "quantity", qty,
                    "subtotal", subtotal
            ));
        }

        BigDecimal totalAmount = itemsTotal.add(deliveryFee);
        String orderNo = "CD" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + String.format("%03d", new Random().nextInt(1000));

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO dining_order(order_no, user_id, student_name, student_phone, canteen_id, canteen_name, delivery_type, delivery_address, total_amount, delivery_fee, status, remark, estimated_delivery_time) VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, orderNo);
            ps.setLong(2, userId);
            ps.setString(3, studentName);
            ps.setString(4, studentPhone);
            ps.setLong(5, canteenId);
            ps.setString(6, canteenName);
            ps.setString(7, deliveryType);
            ps.setString(8, deliveryAddress);
            ps.setBigDecimal(9, totalAmount);
            ps.setBigDecimal(10, deliveryFee);
            ps.setString(11, "PENDING");
            ps.setString(12, remark);
            ps.setObject(13, estimatedAt);
            return ps;
        }, keyHolder);

        Long orderId = keyHolder.getKey().longValue();
        for (Map<String, Object> ri : resolvedItems) {
            jdbc.update(
                    "INSERT INTO order_item(order_id, dish_id, dish_name, unit_price, quantity, subtotal) VALUES (?,?,?,?,?,?)",
                    orderId, ri.get("dishId"), ri.get("dishName"), ri.get("unitPrice"), ri.get("quantity"), ri.get("subtotal")
            );
            jdbc.update("UPDATE dish SET monthly_sales = monthly_sales + ? WHERE id = ?", ri.get("quantity"), ri.get("dishId"));
        }

        return ApiResponse.ok("下单成功", Map.of(
                "id", orderId,
                "orderNo", orderNo,
                "totalAmount", totalAmount,
                "estimatedDeliveryTime", estimatedStr
        ));
    }

    @PutMapping("/api/orders/{id}/status")
    public ApiResponse<Map<String, Object>> updateOrderStatus(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        String status = String.valueOf(body.get("status"));
        Object riderIdObj = body.get("riderId");

        if (riderIdObj != null && !String.valueOf(riderIdObj).isBlank()) {
            Long riderId = Long.valueOf(String.valueOf(riderIdObj));
            Map<String, Object> rider = jdbc.queryForMap("SELECT id, name, phone FROM rider WHERE id = ?", riderId);
            if ("COMPLETED".equals(status)) {
                jdbc.update(
                        "UPDATE dining_order SET status = ?, rider_id = ?, rider_name = ?, rider_phone = ?, delivered_at = NOW() WHERE id = ?",
                        status, riderId, rider.get("name"), rider.get("phone"), id
                );
                jdbc.update("UPDATE rider SET status = 'IDLE', completed_orders = completed_orders + 1 WHERE id = ?", riderId);
            } else {
                jdbc.update(
                        "UPDATE dining_order SET status = ?, rider_id = ?, rider_name = ?, rider_phone = ? WHERE id = ?",
                        status, riderId, rider.get("name"), rider.get("phone"), id
                );
                if ("DELIVERING".equals(status)) {
                    jdbc.update("UPDATE rider SET status = 'BUSY' WHERE id = ?", riderId);
                }
            }
        } else {
            if ("COMPLETED".equals(status)) {
                jdbc.update("UPDATE dining_order SET status = ?, delivered_at = NOW() WHERE id = ?", status, id);
                jdbc.update(
                        "UPDATE rider r JOIN dining_order o ON r.id = o.rider_id SET r.status = 'IDLE', r.completed_orders = r.completed_orders + 1 WHERE o.id = ?",
                        id
                );
            } else {
                jdbc.update("UPDATE dining_order SET status = ? WHERE id = ?", status, id);
            }
        }
        return ApiResponse.ok("订单状态已更新", Map.of("id", id, "status", status));
    }

    // ==================== 6. 食堂与菜品点评 ====================
    @GetMapping("/api/reviews")
    public ApiResponse<List<Map<String, Object>>> listReviews(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) Long canteenId) {
        Long scopedUid = enforceUniversityScope(authHeader, null);
        StringBuilder sql = new StringBuilder("SELECT r.* FROM review r JOIN canteen c ON r.canteen_id = c.id WHERE 1=1");
        List<Object> params = new ArrayList<>();
        if (scopedUid != null) {
            sql.append(" AND c.university_id = ?");
            params.add(scopedUid);
        }
        if (canteenId != null) {
            sql.append(" AND r.canteen_id = ?");
            params.add(canteenId);
        }
        sql.append(" ORDER BY r.id DESC");
        return ApiResponse.ok(jdbc.queryForList(sql.toString(), params.toArray()));
    }

    @PostMapping("/api/reviews")
    public ApiResponse<Map<String, Object>> createReview(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body) {
        Long canteenId = Long.valueOf(String.valueOf(body.getOrDefault("canteenId", 1)));
        Map<String, Object> canteen = jdbc.queryForMap("SELECT name, university_id FROM canteen WHERE id = ?", canteenId);
        Long scopedUid = enforceUniversityScope(authHeader, null);
        if (scopedUid != null && canteen.get("university_id") != null
                && ((Number) canteen.get("university_id")).longValue() != scopedUid) {
            return ApiResponse.error(403, "仅限本校成员点评本校食堂");
        }
        String canteenName = String.valueOf(canteen.get("name"));
        Long dishId = body.get("dishId") != null && !String.valueOf(body.get("dishId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("dishId"))) : null;
        String dishName = dishId != null
                ? jdbc.queryForObject("SELECT name FROM dish WHERE id = ?", String.class, dishId)
                : String.valueOf(body.getOrDefault("dishName", "整体就餐体验"));
        Long userId = Long.valueOf(String.valueOf(body.getOrDefault("userId", 2)));
        String userNickname = String.valueOf(body.getOrDefault("userNickname", "计算机学院-李明"));
        int rating = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("rating", 5)))));
        int tasteScore = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("tasteScore", rating)))));
        int deliveryScore = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("deliveryScore", rating)))));
        String content = String.valueOf(body.getOrDefault("content", "")).trim();
        String imageUrl = body.get("imageUrl") != null ? String.valueOf(body.get("imageUrl")) : null;

        if (content.isBlank()) {
            return ApiResponse.error(400, "点评内容不能为空");
        }
        if (containsSensitiveWord(content, userNickname, dishName)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }

        Map<String, Object> authUser = resolveUser(authHeader);
        if (authUser != null && authUser.get("id") != null) {
            userId = Long.valueOf(String.valueOf(authUser.get("id")));
            if (authUser.get("nickname") != null && !String.valueOf(authUser.get("nickname")).isBlank()) {
                userNickname = String.valueOf(authUser.get("nickname"));
            }
        }
        final Long finalUserId = userId;
        final String finalUserNickname = userNickname;

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO review(canteen_id, canteen_name, dish_id, dish_name, user_id, user_nickname, rating, taste_score, delivery_score, content, image_url) VALUES (?,?,?,?,?,?,?,?,?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, canteenId);
            ps.setString(2, canteenName);
            if (dishId != null) ps.setLong(3, dishId); else ps.setNull(3, java.sql.Types.BIGINT);
            ps.setString(4, dishName);
            ps.setLong(5, finalUserId);
            ps.setString(6, finalUserNickname);
            ps.setInt(7, rating);
            ps.setInt(8, tasteScore);
            ps.setInt(9, deliveryScore);
            ps.setString(10, content);
            ps.setString(11, imageUrl);
            return ps;
        }, keyHolder);

        refreshCanteenRating(canteenId);
        return ApiResponse.ok("点评发布成功", Map.of("id", keyHolder.getKey().longValue()));
    }

    private void refreshCanteenRating(Long canteenId) {
        jdbc.update(
                "UPDATE canteen SET rating = COALESCE((SELECT ROUND(AVG(rating), 2) FROM review WHERE canteen_id = ? AND status = 'PUBLISHED'), 4.80) WHERE id = ?",
                canteenId, canteenId
        );
        try { redis.delete("campus:canteens:all"); } catch (Exception ignored) {}
    }

    @PutMapping("/api/reviews/{id}")
    public ApiResponse<Map<String, Object>> updateReview(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        Map<String, Object> user = resolveUser(authHeader);
        if (user == null) {
            return ApiResponse.error(401, "请先登录后再修改评论");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, user_id, canteen_id FROM review WHERE id = ?", id);
        if (rows.isEmpty()) {
            return ApiResponse.error(404, "评论不存在");
        }
        Map<String, Object> existing = rows.get(0);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(String.valueOf(user.get("role")));
        long currentUid = ((Number) user.get("id")).longValue();
        long ownerUid = existing.get("user_id") != null ? ((Number) existing.get("user_id")).longValue() : -1L;
        if (!isAdmin && currentUid != ownerUid) {
            return ApiResponse.error(403, "仅可修改自己发布的评论");
        }

        String content = String.valueOf(body.getOrDefault("content", "")).trim();
        if (content.isBlank()) {
            return ApiResponse.error(400, "点评内容不能为空");
        }
        if (containsSensitiveWord(content)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        int rating = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("rating", 5)))));
        int tasteScore = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("tasteScore", rating)))));
        int deliveryScore = Math.max(1, Math.min(5, Integer.parseInt(String.valueOf(body.getOrDefault("deliveryScore", rating)))));

        jdbc.update(
                "UPDATE review SET rating = ?, taste_score = ?, delivery_score = ?, content = ? WHERE id = ?",
                rating, tasteScore, deliveryScore, content, id
        );
        Long canteenId = ((Number) existing.get("canteen_id")).longValue();
        refreshCanteenRating(canteenId);
        return ApiResponse.ok("评论修改成功", Map.of("id", id, "rating", rating, "content", content));
    }

    @DeleteMapping("/api/reviews/{id}")
    public ApiResponse<String> deleteReview(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id) {
        Map<String, Object> user = resolveUser(authHeader);
        if (user == null) {
            return ApiResponse.error(401, "请先登录后再删除评论");
        }
        List<Map<String, Object>> rows = jdbc.queryForList("SELECT id, user_id, canteen_id FROM review WHERE id = ?", id);
        if (rows.isEmpty()) {
            return ApiResponse.error(404, "评论不存在");
        }
        Map<String, Object> existing = rows.get(0);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(String.valueOf(user.get("role")));
        long currentUid = ((Number) user.get("id")).longValue();
        long ownerUid = existing.get("user_id") != null ? ((Number) existing.get("user_id")).longValue() : -1L;
        if (!isAdmin && currentUid != ownerUid) {
            return ApiResponse.error(403, "仅可删除自己发布的评论");
        }

        Long canteenId = ((Number) existing.get("canteen_id")).longValue();
        jdbc.update("DELETE FROM review WHERE id = ?", id);
        refreshCanteenRating(canteenId);
        return ApiResponse.ok("评论已删除", "OK");
    }

    @PutMapping("/api/reviews/{id}/reply")
    public ApiResponse<String> replyReview(@PathVariable Long id, @RequestBody Map<String, String> body) {
        String reply = body.getOrDefault("reply", "").trim();
        if (containsSensitiveWord(reply)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        jdbc.update("UPDATE review SET reply = ? WHERE id = ?", reply, id);
        return ApiResponse.ok("回复成功", "OK");
    }

    @PutMapping("/api/reviews/{id}/status")
    public ApiResponse<String> toggleReviewStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        jdbc.update("UPDATE review SET status = ? WHERE id = ?", body.getOrDefault("status", "PUBLISHED"), id);
        return ApiResponse.ok("状态已更新", "OK");
    }

    // ==================== 6.5 校园投诉与反馈中心（商家/配送员/管理员可见可处理） ====================
    private volatile boolean complaintTableReady = false;

    private synchronized void ensureComplaintTable() {
        if (complaintTableReady) return;
        jdbc.execute(
                "CREATE TABLE IF NOT EXISTS complaint (" +
                "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, " +
                "user_id BIGINT NOT NULL, " +
                "user_nickname VARCHAR(64) DEFAULT NULL, " +
                "user_role VARCHAR(32) DEFAULT 'STUDENT', " +
                "university_id BIGINT DEFAULT NULL, " +
                "canteen_id BIGINT DEFAULT NULL, " +
                "target_type VARCHAR(32) NOT NULL DEFAULT 'MERCHANT', " +
                "order_no VARCHAR(64) DEFAULT NULL, " +
                "title VARCHAR(120) NOT NULL, " +
                "content TEXT NOT NULL, " +
                "status VARCHAR(32) NOT NULL DEFAULT 'PENDING', " +
                "reply TEXT DEFAULT NULL, " +
                "replied_by VARCHAR(64) DEFAULT NULL, " +
                "replied_role VARCHAR(32) DEFAULT NULL, " +
                "created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='校园投诉与反馈表'"
        );
        Integer cnt = jdbc.queryForObject("SELECT COUNT(*) FROM complaint", Integer.class);
        if (cnt != null && cnt == 0) {
            jdbc.update(
                    "INSERT INTO complaint(user_id, user_nickname, user_role, university_id, canteen_id, target_type, order_no, title, content, status) VALUES " +
                    "(2, '计算机学院-李明', 'STUDENT', 1, 1, 'RIDER', 'CD20261222001', '午高峰送达稍有延迟', '12点下单预计20分钟送达，实际32分钟才放到餐柜，希望高峰期提前提示。', 'PENDING'), " +
                    "(2, '计算机学院-李明', 'STUDENT', 1, 1, 'MERCHANT', 'CD20261222002', '打包餐盒漏汤提醒', '酸菜炖粉条打包盖子未扣紧，有一点漏汤，希望商家加强封口。', 'PENDING')"
            );
        }
        complaintTableReady = true;
    }

    @GetMapping("/api/complaints")
    public ApiResponse<List<Map<String, Object>>> listComplaints(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String targetType
    ) {
        ensureComplaintTable();
        Map<String, Object> user = resolveUser(authHeader);
        if (user == null) {
            return ApiResponse.error(401, "请先登录");
        }
        String role = String.valueOf(user.getOrDefault("role", "STUDENT")).toUpperCase(Locale.ROOT);
        Long uid = ((Number) user.get("id")).longValue();
        Long univId = user.get("university_id") != null ? ((Number) user.get("university_id")).longValue() : null;

        StringBuilder sql = new StringBuilder(
                "SELECT cp.id, cp.user_id, cp.user_nickname, cp.user_role, cp.university_id, " +
                "u.name AS university_name, u.short_name AS university_short, " +
                "cp.canteen_id, c.name AS canteen_name, cp.target_type, cp.order_no, " +
                "cp.title, cp.content, cp.status, cp.reply, cp.replied_by, cp.replied_role, " +
                "DATE_FORMAT(cp.created_at, '%Y-%m-%d %H:%i') AS created_at_str, " +
                "DATE_FORMAT(cp.updated_at, '%Y-%m-%d %H:%i') AS updated_at_str " +
                "FROM complaint cp " +
                "LEFT JOIN university u ON cp.university_id = u.id " +
                "LEFT JOIN canteen c ON cp.canteen_id = c.id " +
                "WHERE 1=1"
        );
        List<Object> args = new ArrayList<>();
        if ("ADMIN".equals(role)) {
            // 管理员可查看全平台所有投诉
        } else if ("MERCHANT".equals(role) || "RIDER".equals(role)) {
            // 商家与配送员可查看本校所有投诉信息
            if (univId != null) {
                sql.append(" AND (cp.university_id = ? OR cp.university_id IS NULL)");
                args.add(univId);
            }
        } else {
            // 学生查看自己提交的投诉记录
            sql.append(" AND cp.user_id = ?");
            args.add(uid);
        }
        if (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) {
            sql.append(" AND cp.status = ?");
            args.add(status.trim().toUpperCase(Locale.ROOT));
        }
        if (targetType != null && !targetType.isBlank() && !"ALL".equalsIgnoreCase(targetType)) {
            sql.append(" AND cp.target_type = ?");
            args.add(targetType.trim().toUpperCase(Locale.ROOT));
        }
        sql.append(" ORDER BY FIELD(cp.status, 'PENDING', 'PROCESSING', 'RESOLVED'), cp.id DESC");
        return ApiResponse.ok(jdbc.queryForList(sql.toString(), args.toArray()));
    }

    @PostMapping("/api/complaints")
    public ApiResponse<Map<String, Object>> createComplaint(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body
    ) {
        ensureComplaintTable();
        Map<String, Object> user = resolveUser(authHeader);
        if (user == null) {
            return ApiResponse.error(401, "请先登录后再提交投诉");
        }
        String targetType = String.valueOf(body.getOrDefault("targetType", "MERCHANT")).trim().toUpperCase(Locale.ROOT);
        if (!Set.of("MERCHANT", "RIDER", "PLATFORM").contains(targetType)) {
            targetType = "MERCHANT";
        }
        String title = String.valueOf(body.getOrDefault("title", "")).trim();
        String content = String.valueOf(body.getOrDefault("content", "")).trim();
        String orderNo = String.valueOf(body.getOrDefault("orderNo", "")).trim();
        Long canteenId = body.get("canteenId") != null && !String.valueOf(body.get("canteenId")).isBlank()
                ? Long.valueOf(String.valueOf(body.get("canteenId"))) : null;
        if (canteenId != null && canteenId <= 0) canteenId = null;

        if (title.isBlank() || content.isBlank()) {
            return ApiResponse.error(400, "请填写投诉标题与详细说明");
        }
        if (containsSensitiveWord(title, content)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }

        Long uid = ((Number) user.get("id")).longValue();
        String nickname = String.valueOf(user.getOrDefault("nickname", user.getOrDefault("username", "校园用户")));
        String role = String.valueOf(user.getOrDefault("role", "STUDENT"));
        Long univId = user.get("university_id") != null ? ((Number) user.get("university_id")).longValue() : null;

        KeyHolder kh = new GeneratedKeyHolder();
        final Long fCanteenId = canteenId;
        final String fTarget = targetType;
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO complaint(user_id, user_nickname, user_role, university_id, canteen_id, target_type, order_no, title, content, status) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,'PENDING')",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setLong(1, uid);
            ps.setString(2, nickname);
            ps.setString(3, role);
            if (univId != null) ps.setLong(4, univId); else ps.setNull(4, java.sql.Types.BIGINT);
            if (fCanteenId != null) ps.setLong(5, fCanteenId); else ps.setNull(5, java.sql.Types.BIGINT);
            ps.setString(6, fTarget);
            ps.setString(7, orderNo.isBlank() ? null : orderNo);
            ps.setString(8, title);
            ps.setString(9, content);
            return ps;
        }, kh);
        return ApiResponse.ok("投诉已提交，商家/配送员/管理员将尽快查看处理", Map.of("id", kh.getKey().longValue(), "status", "PENDING"));
    }

    @PutMapping("/api/complaints/{id}/handle")
    public ApiResponse<String> handleComplaint(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @PathVariable Long id,
            @RequestBody Map<String, String> body
    ) {
        ensureComplaintTable();
        Map<String, Object> user = resolveUser(authHeader);
        if (user == null) {
            return ApiResponse.error(401, "请先登录");
        }
        String role = String.valueOf(user.getOrDefault("role", "STUDENT")).toUpperCase(Locale.ROOT);
        if (!Set.of("MERCHANT", "RIDER", "ADMIN").contains(role)) {
            return ApiResponse.error(403, "仅商家、配送员或管理员可处理投诉");
        }
        String reply = body.getOrDefault("reply", "").trim();
        String status = body.getOrDefault("status", "RESOLVED").trim().toUpperCase(Locale.ROOT);
        if (!Set.of("PENDING", "PROCESSING", "RESOLVED").contains(status)) {
            status = "RESOLVED";
        }
        if (containsSensitiveWord(reply)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }
        String handlerName = String.valueOf(user.getOrDefault("nickname", user.getOrDefault("username", "处理人")));
        int rows = jdbc.update(
                "UPDATE complaint SET status = ?, reply = ?, replied_by = ?, replied_role = ? WHERE id = ?",
                status, reply.isBlank() ? null : reply, handlerName, role, id
        );
        if (rows == 0) {
            return ApiResponse.error(404, "投诉记录不存在");
        }
        return ApiResponse.ok("投诉处理结果已保存", "OK");
    }

    // ==================== 7. 图片上传 (真实阿里云 OSS 直传 / 本地降级) ====================
    private String uploadToAliyunOss(byte[] bytes, String objectKey, String contentType) throws Exception {
        String cleanEndpoint = ossEndpoint.trim().replaceFirst("^https?://", "");
        String bucket = ossBucket.trim();
        String akId = ossAccessKeyId.trim();
        String akSecret = ossAccessKeySecret.trim();

        java.text.SimpleDateFormat sdf = new java.text.SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", java.util.Locale.US);
        sdf.setTimeZone(java.util.TimeZone.getTimeZone("GMT"));
        String gmtDate = sdf.format(new java.util.Date());

        String canonicalResource = "/" + bucket + "/" + objectKey;
        String stringToSign = "PUT\n\n" + contentType + "\n" + gmtDate + "\n" + canonicalResource;

        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA1");
        mac.init(new javax.crypto.spec.SecretKeySpec(akSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA1"));
        String signature = java.util.Base64.getEncoder().encodeToString(
                mac.doFinal(stringToSign.getBytes(java.nio.charset.StandardCharsets.UTF_8))
        );

        String targetUrl = "https://" + bucket + "." + cleanEndpoint + "/" + objectKey;
        java.net.HttpURLConnection conn = (java.net.HttpURLConnection) java.net.URI.create(targetUrl).toURL().openConnection();
        conn.setRequestMethod("PUT");
        conn.setDoOutput(true);
        conn.setConnectTimeout(10000);
        conn.setReadTimeout(20000);
        conn.setRequestProperty("Date", gmtDate);
        conn.setRequestProperty("Content-Type", contentType);
        conn.setRequestProperty("Authorization", "OSS " + akId + ":" + signature);
        try (java.io.OutputStream os = conn.getOutputStream()) {
            os.write(bytes);
        }
        int code = conn.getResponseCode();
        if (code >= 200 && code < 300) {
            return targetUrl;
        }
        String errBody = "";
        try (java.io.InputStream es = conn.getErrorStream()) {
            if (es != null) errBody = new String(es.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ignored) {}
        throw new RuntimeException("OSS HTTP " + code + " " + errBody);
    }

    @PostMapping("/api/upload")
    public ApiResponse<Map<String, Object>> upload(@RequestParam("file") MultipartFile file) {
        if (file.isEmpty()) {
            return ApiResponse.error(400, "上传文件为空");
        }
        try {
            byte[] bytes = file.getBytes();
            String orig = file.getOriginalFilename() != null ? file.getOriginalFilename() : "img.png";
            String ext = orig.contains(".") ? orig.substring(orig.lastIndexOf(".")).toLowerCase() : ".png";
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;
            String contentType = file.getContentType();
            if (contentType == null || contentType.isBlank()) {
                contentType = switch (ext) {
                    case ".jpg", ".jpeg" -> "image/jpeg";
                    case ".gif" -> "image/gif";
                    case ".webp" -> "image/webp";
                    default -> "image/png";
                };
            }

            // Always keep a local copy for fallback/offline safety
            File dir = new File(localUploadDir);
            if (!dir.exists()) dir.mkdirs();
            java.nio.file.Files.write(new File(dir, filename).toPath(), bytes);

            boolean ossConfigured = ossAccessKeyId != null && !ossAccessKeyId.isBlank() && !ossAccessKeyId.startsWith("YOUR_")
                    && ossAccessKeySecret != null && !ossAccessKeySecret.isBlank() && !ossAccessKeySecret.startsWith("YOUR_");

            String url = "/prod-api/uploads/" + filename;
            String storage = "local-fallback";
            String ossNote = "";
            if (ossConfigured) {
                try {
                    String objectKey = "campus-dining/" + filename;
                    url = uploadToAliyunOss(bytes, objectKey, contentType);
                    storage = "aliyun-oss (" + ossBucket + ")";
                } catch (Exception ossEx) {
                    ossNote = ossEx.getMessage();
                }
            }

            Map<String, Object> data = new LinkedHashMap<>();
            data.put("url", url);
            data.put("storage", storage);
            data.put("bucket", ossBucket);
            data.put("endpoint", ossEndpoint);
            if (!ossNote.isBlank()) {
                data.put("ossFallbackReason", ossNote);
            }
            return ApiResponse.ok("上传成功", data);
        } catch (Exception e) {
            return ApiResponse.error(500, "文件上传失败: " + e.getMessage());
        }
    }

    // ==================== 8. AI 智能客服 (对接百度千帆 v2 大模型 + 本校实时查库) ====================
    @SuppressWarnings("unchecked")
    private String callQianfan(List<Map<String, String>> messages) {
        if (qianfanApiKey == null || qianfanApiKey.isBlank()) {
            return null;
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "Bearer " + qianfanApiKey.trim());
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("model", qianfanModel);
        payload.put("messages", messages);
        payload.put("temperature", 0.6);
        Map<String, Object> resp = restTemplate.postForObject(qianfanUrl, new HttpEntity<>(payload, headers), Map.class);
        if (resp != null && resp.get("choices") instanceof List<?> choices && !choices.isEmpty()) {
            Object first = choices.get(0);
            if (first instanceof Map<?, ?> choiceMap && choiceMap.get("message") instanceof Map<?, ?> msgMap) {
                Object content = msgMap.get("content");
                if (content != null && !String.valueOf(content).isBlank()) {
                    return String.valueOf(content).trim();
                }
            }
        }
        return null;
    }

    private String buildCampusContext(Map<String, Object> user) {
        StringBuilder ctx = new StringBuilder();
        ctx.append("你是「智膳校园」高校食堂外卖与点评平台的专属AI智能客服，请用亲切、简洁、条理清晰的中文回答学生、配送员或商家的问题。\n");
        ctx.append("平台规则：支持校园外卖送餐（约20-25分钟送达）与食堂窗口预约自提（免配送费，约10分钟可取）；如收到送达通知后2小时内未取餐或外卖柜无法开启，可联系订单上的骑手电话远程开柜；每日午晚高峰有限时秒杀8.5折~9折优惠。\n");

        Long univId = user != null && user.get("university_id") != null ? Long.valueOf(String.valueOf(user.get("university_id"))) : null;
        String univName = user != null && user.get("university_name") != null ? String.valueOf(user.get("university_name")) : "哈尔滨高校联盟";
        if (user != null) {
            ctx.append("当前登录用户：").append(user.getOrDefault("nickname", "同学"))
               .append("，身份：").append(roleLabel(String.valueOf(user.getOrDefault("role", "STUDENT"))))
               .append("，所属学校：").append(univName).append("。\n");
        }

        // 查询本校食堂与在售菜品档口
        List<Map<String, Object>> dishList = univId != null
                ? jdbc.queryForList(
                    "SELECT c.name AS canteen_name, c.delivery_fee, c.avg_delivery_min, d.stall_name, d.name, d.price, d.monthly_sales " +
                    "FROM dish d JOIN canteen c ON d.canteen_id = c.id WHERE c.university_id = ? ORDER BY d.monthly_sales DESC LIMIT 12", univId)
                : jdbc.queryForList(
                    "SELECT c.name AS canteen_name, c.delivery_fee, c.avg_delivery_min, d.stall_name, d.name, d.price, d.monthly_sales " +
                    "FROM dish d JOIN canteen c ON d.canteen_id = c.id ORDER BY d.monthly_sales DESC LIMIT 12");
        if (!dishList.isEmpty()) {
            ctx.append("本校当前热门食堂档口与在售菜品：\n");
            for (Map<String, Object> d : dishList) {
                ctx.append("- ").append(d.get("canteen_name")).append(" / ").append(d.get("stall_name"))
                   .append("：").append(d.get("name")).append(" ¥").append(d.get("price"))
                   .append("（月销").append(d.get("monthly_sales")).append("，配送费¥").append(d.get("delivery_fee"))
                   .append("，约").append(d.get("avg_delivery_min")).append("分钟）\n");
            }
        }

        // 查询当前用户最近3笔订单及送达时间
        if (user != null && user.get("id") != null) {
            Long uid = Long.valueOf(String.valueOf(user.get("id")));
            List<Map<String, Object>> myOrders = jdbc.queryForList(
                    "SELECT o.order_no, c.name AS canteen_name, o.status, o.total_amount, o.delivery_address, " +
                    "DATE_FORMAT(o.estimated_delivery_time, '%Y-%m-%d %H:%i') AS est_time, " +
                    "DATE_FORMAT(o.delivered_at, '%Y-%m-%d %H:%i') AS done_time, " +
                    "r.name AS rider_name, r.phone AS rider_phone " +
                    "FROM dining_order o LEFT JOIN canteen c ON o.canteen_id = c.id LEFT JOIN rider r ON o.rider_id = r.id " +
                    "WHERE o.user_id = ? ORDER BY o.id DESC LIMIT 3", uid);
            if (!myOrders.isEmpty()) {
                ctx.append("该用户最近订单记录：\n");
                for (Map<String, Object> o : myOrders) {
                    ctx.append("- 单号 ").append(o.get("order_no")).append(" | ").append(o.get("canteen_name"))
                       .append(" | 状态：").append(o.get("status")).append(" | 金额：¥").append(o.get("total_amount"))
                       .append(" | 预计送达：").append(o.get("est_time"));
                    if (o.get("done_time") != null) ctx.append(" | 实际送达：").append(o.get("done_time"));
                    if (o.get("rider_name") != null) ctx.append(" | 骑手：").append(o.get("rider_name")).append("(").append(o.get("rider_phone")).append(")");
                    ctx.append("\n");
                }
            }
        }
        ctx.append("请基于以上真实校园数据直接回答用户问题，不要编造不存在的菜品或订单。");
        return ctx.toString();
    }

    @SuppressWarnings("unchecked")
    @PostMapping("/api/ai/chat")
    public ApiResponse<Map<String, Object>> aiChat(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody Map<String, Object> body) {
        String prompt = String.valueOf(body.getOrDefault("prompt", "")).trim();
        Object rawHistory = body.getOrDefault("history", List.of());
        if (prompt.isBlank()) {
            return ApiResponse.error(400, "提问内容不能为空");
        }
        if (containsSensitiveWord(prompt)) {
            return ApiResponse.error(400, SENSITIVE_MSG);
        }

        Map<String, Object> user = resolveUser(authHeader);
        List<List<String>> cleanHistory = new ArrayList<>();
        if (rawHistory instanceof List<?> hList) {
            for (Object pairObj : hList) {
                if (pairObj instanceof List<?> pair && pair.size() >= 2) {
                    cleanHistory.add(List.of(String.valueOf(pair.get(0)), String.valueOf(pair.get(1))));
                }
            }
        }

        // 1. 优先调用百度千帆 v2 大模型 (ernie-5.1) + 实时校园业务上下文
        if (qianfanApiKey != null && !qianfanApiKey.isBlank()) {
            try {
                List<Map<String, String>> messages = new ArrayList<>();
                messages.add(Map.of("role", "system", "content", buildCampusContext(user)));
                int start = Math.max(0, cleanHistory.size() - 6);
                for (int i = start; i < cleanHistory.size(); i++) {
                    messages.add(Map.of("role", "user", "content", cleanHistory.get(i).get(0)));
                    messages.add(Map.of("role", "assistant", "content", cleanHistory.get(i).get(1)));
                }
                messages.add(Map.of("role", "user", "content", prompt));

                String answer = callQianfan(messages);
                if (answer != null) {
                    cleanHistory.add(List.of(prompt, answer));
                    return ApiResponse.ok(Map.of(
                            "response", answer,
                            "history", cleanHistory,
                            "status", 200,
                            "mode", "baidu-qianfan",
                            "model", qianfanModel
                    ));
                }
            } catch (Exception e) {
                // Fall through to secondary/fallback below
            }
        }

        // 2. 次选私有化 GPU 节点
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            Map<String, Object> payload = Map.of("prompt", prompt, "history", cleanHistory);
            Map<String, Object> resp = restTemplate.postForObject(chatglmApiUrl, new HttpEntity<>(payload, headers), Map.class);
            if (resp != null) {
                return ApiResponse.ok(resp);
            }
        } catch (Exception ignored) {
        }

        String fallback = buildSmartDbFallback(user, prompt);
        cleanHistory.add(List.of(prompt, fallback));
        return ApiResponse.ok(Map.of(
                "response", fallback,
                "history", cleanHistory,
                "status", 200,
                "mode", "campus-smart-db"
        ));
    }

    private String buildSmartDbFallback(Map<String, Object> user, String prompt) {
        String q = prompt.toLowerCase();
        Long univId = user != null && user.get("university_id") != null ? Long.valueOf(String.valueOf(user.get("university_id"))) : null;
        String univName = user != null && user.get("university_name") != null ? String.valueOf(user.get("university_name")) : "本校";

        // 1. 查询个人最新订单与预计/实际送达时间
        if (q.contains("订单") || q.contains("送达") || q.contains("到哪") || q.contains("多久") || q.contains("骑手")) {
            if (user != null && user.get("id") != null) {
                Long uid = Long.valueOf(String.valueOf(user.get("id")));
                List<Map<String, Object>> myOrders = jdbc.queryForList(
                        "SELECT o.order_no, c.name AS canteen_name, o.status, o.total_amount, o.delivery_address, " +
                        "DATE_FORMAT(o.estimated_delivery_time, '%Y-%m-%d %H:%i') AS est_time, " +
                        "DATE_FORMAT(o.delivered_at, '%Y-%m-%d %H:%i') AS done_time, " +
                        "r.name AS rider_name, r.phone AS rider_phone " +
                        "FROM dining_order o LEFT JOIN canteen c ON o.canteen_id = c.id LEFT JOIN rider r ON o.rider_id = r.id " +
                        "WHERE o.user_id = ? ORDER BY o.id DESC LIMIT 2", uid);
                if (!myOrders.isEmpty()) {
                    StringBuilder sb = new StringBuilder("📦 为您查到最近订单状态：\n");
                    for (Map<String, Object> o : myOrders) {
                        sb.append("• 单号 ").append(o.get("order_no")).append("（").append(o.get("canteen_name")).append("）\n")
                          .append("  状态：").append(o.get("status")).append(" | 金额：¥").append(o.get("total_amount")).append("\n");
                        if (o.get("est_time") != null) sb.append("  ⏱️ 预计送达：").append(o.get("est_time")).append("\n");
                        if (o.get("done_time") != null) sb.append("  ✅ 实际送达：").append(o.get("done_time")).append("\n");
                        if (o.get("rider_name") != null) sb.append("  🛵 骑手：").append(o.get("rider_name")).append("（").append(o.get("rider_phone")).append("）\n");
                    }
                    return sb.toString().trim();
                }
            }
            return "📦 您当前暂无下单记录，前往「食堂档口」下单后即可实时查看预计送达时间与骑手信息（校园外卖平均 20 分钟送达）。";
        }

        // 2. 餐柜/超时/售后问题
        if (q.contains("餐柜") || q.contains("打不开") || q.contains("超时") || q.contains("投诉") || q.contains("退款")) {
            return "🛡️ 校园售后指引：\n1. 外卖柜打不开：请在「我的外卖配送」中直接拨打对应订单骑手电话，骑手可为您远程开柜；\n2. 配送超时或餐品异常：可在订单页核对预计送达时间，并在「食堂点评」或联系食堂档口第一时间处理补发/赔付。";
        }

        // 3. 预约自提
        if (q.contains("自提") || q.contains("自取") || q.contains("免配送")) {
            return "🛍️ 预约自提攻略：\n在首页点击「预约自提」或下单时选择「食堂窗口到店自取」，即可享受 0 元配送费，预计 10 分钟出餐免排队！";
        }

        // 4. 默认：实时推荐本校销量最高的热门菜品与档口
        List<Map<String, Object>> topDishes = univId != null
                ? jdbc.queryForList(
                    "SELECT c.name AS canteen_name, c.avg_delivery_min, d.stall_name, d.name, d.price, d.monthly_sales " +
                    "FROM dish d JOIN canteen c ON d.canteen_id = c.id WHERE c.university_id = ? ORDER BY d.monthly_sales DESC LIMIT 3", univId)
                : jdbc.queryForList(
                    "SELECT c.name AS canteen_name, c.avg_delivery_min, d.stall_name, d.name, d.price, d.monthly_sales " +
                    "FROM dish d JOIN canteen c ON d.canteen_id = c.id ORDER BY d.monthly_sales DESC LIMIT 3");
        StringBuilder sb = new StringBuilder("🔥 为您推荐「").append(univName).append("」当前人气 TOP3 招牌美食：\n");
        for (int i = 0; i < topDishes.size(); i++) {
            Map<String, Object> d = topDishes.get(i);
            sb.append(i + 1).append(". ").append(d.get("name")).append("（¥").append(d.get("price")).append(" · 月销").append(d.get("monthly_sales")).append("）\n")
              .append("   🏪 档口：").append(d.get("stall_name")).append("（").append(d.get("canteen_name")).append("，约").append(d.get("avg_delivery_min")).append("分钟送达）\n");
        }
        sb.append("💡 您可以直接点击「食堂档口」进店点餐，或继续问我订单进度、自提免配送费等问题~");
        return sb.toString();
    }

    // ==================== 9. AI 运营与食安报告分析 (对接百度千帆大模型) ====================
    @GetMapping("/api/ai/reports")
    public ApiResponse<List<Map<String, Object>>> listReports() {
        return ApiResponse.ok(jdbc.queryForList("SELECT * FROM ai_report ORDER BY id DESC LIMIT 10"));
    }

    @PostMapping("/api/ai/reports/analyze")
    public ApiResponse<Map<String, Object>> generateAiReport() {
        Integer totalOrders = jdbc.queryForObject("SELECT COUNT(*) FROM dining_order", Integer.class);
        BigDecimal totalRevenue = jdbc.queryForObject("SELECT COALESCE(SUM(total_amount),0) FROM dining_order WHERE status != 'CANCELLED'", BigDecimal.class);
        BigDecimal avgRating = jdbc.queryForObject("SELECT COALESCE(ROUND(AVG(rating),2), 4.85) FROM review WHERE status = 'PUBLISHED'", BigDecimal.class);
        List<Map<String, Object>> topDishes = jdbc.queryForList("SELECT name, monthly_sales FROM dish ORDER BY monthly_sales DESC LIMIT 3");

        StringBuilder topStr = new StringBuilder();
        for (int i = 0; i < topDishes.size(); i++) {
            Map<String, Object> d = topDishes.get(i);
            topStr.append(i + 1).append(". ").append(d.get("name")).append("（月销 ").append(d.get("monthly_sales")).append(" 份）");
            if (i < topDishes.size() - 1) topStr.append("；");
        }

        boolean qianfanConfigured = qianfanApiKey != null && !qianfanApiKey.isBlank();
        String provider = qianfanConfigured ? "baidu-qianfan (" + qianfanModel + ")" : "baidu-qianfan-sim (" + qianfanModel + ")";
        String title = "校园食堂实时运营与口碑 AI 分析报告 (" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("MM-dd HH:mm")) + ")";
        String summary = null;

        if (qianfanConfigured) {
            try {
                String reportPrompt = String.format(
                        "请根据以下校园食堂实时运营数据，生成一份200字以内的专业运营与食安改进建议报告（分【数据概览】【热销分析】【优化建议】三段）：" +
                        "累计订单 %d 单，总营业额 ¥%s，学生综合口碑评分 %s/5.0，热销TOP3菜品：%s。",
                        totalOrders, totalRevenue, avgRating, topStr
                );
                summary = callQianfan(List.of(
                        Map.of("role", "system", "content", "你是高校食堂运营与食品安全分析专家。"),
                        Map.of("role", "user", "content", reportPrompt)
                ));
            } catch (Exception ignored) {
            }
        }

        if (summary == null || summary.isBlank()) {
            summary = String.format(
                    "【数据概览】累计订单 %d 单，总营业额 ¥%s，学生综合口碑评分 %s / 5.0。\n" +
                    "【热销菜品 TOP3】%s。\n" +
                    "【配送与食安建议】当前校园专送与勤工助学骑手运力稳定；建议午晚高峰提前预备热销菜品原料，持续关注配送时效与保温质量。",
                    totalOrders, totalRevenue, avgRating, topStr
            );
        }

        final String finalSummary = summary;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement(
                    "INSERT INTO ai_report(title, provider, summary) VALUES (?,?,?)",
                    Statement.RETURN_GENERATED_KEYS
            );
            ps.setString(1, title);
            ps.setString(2, provider);
            ps.setString(3, finalSummary);
            return ps;
        }, keyHolder);

        return ApiResponse.ok("AI 报告生成成功", Map.of(
                "id", keyHolder.getKey().longValue(),
                "title", title,
                "provider", provider,
                "summary", finalSummary
        ));
    }
}
