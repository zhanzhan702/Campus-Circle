package com.campus.service.seed;

import java.util.List;

/**
 * 由旧版 Express 种子脚本（_express-old/scripts/seed-data.js、init-db.js）抽取的静态演示数据。
 * 仅保留中文展示内容（话题、动态、评论、活动、私信、通知），供 {@link DataInitializer} 使用。
 *
 * <p>注意：本文件为一次性生成结果，运行时不再依赖旧 Express 工程。</p>
 */
public final class SeedData {

    private SeedData() {
    }

    public record StudentSeed(String account, String name, String college, String className, int points) {
    }

    public record ActivitySeed(String title, String category, String cover, String intro, String content,
                               String location, String publisher, String organizer, String guideName, String level,
                               int startDay, int startHour, int startMinute,
                               int endDay, int endHour, int endMinute,
                               int deadlineDay, int deadlineHour, int deadlineMinute,
                               int maxParticipants, boolean needSignin, String signinCode, int points) {
    }

    public record PostSeed(int userIndex, String topic, String content, List<String> images,
                           int likeBase, int viewBase, int hoursAgo, String type) {
    }

    public record ChatMessageSeed(boolean fromMe, String content, int hoursAgo) {
    }

    public record ChatSeed(String otherAccount, List<ChatMessageSeed> messages) {
    }

    public record NotificationSeed(String type, String title, String content,
                                   Integer activityIndex, Integer postIndex, boolean unread) {
    }

    /** 10 个动态话题名 */
    public static final List<String> TOPICS = List.of("校园日常", "学习打卡", "社团招新", "美食推荐", "运动打卡", "考研上岸", "求职实习", "校园活动", "摄影日常", "失物招领");

    /** 活动分类字典（与前端 ACTIVITY_CATEGORIES 一致） */
    public static final List<String> ACTIVITY_CATEGORIES = List.of(
            "思想引领", "志愿服务", "文体活动", "学术讲座", "实践实习", "社团风采", "心理健康", "劳动教育");

    /** 头像配色池 */
    public static final List<String> AVATAR_COLORS = List.of("#2f6fed", "#7c3aed", "#db2777", "#f59e0b", "#16a34a", "#0ea5e9", "#f97316", "#6366f1", "#14b8a6", "#ef4444");

    /** 评论文案池 */
    public static final List<String> COMMENT_TEXTS = List.of("好看！", "同求一起自习", "我也去了，人超多", "求具体位置", "哈哈哈哈太真实了", "已收藏，谢谢分享", "明天就去试试", "图拍得真好", "加油！", "一起打卡", "同学你好，可以私信我一下吗", "这个我也想知道", "太卷了吧", "支持支持", "学到了！", "这周我也去", "有没有组队的", "羡慕了", "蹲一个后续", "已私信～");

    /** 20 个学生种子（含演示学生 20240101 林晓雨） */
    public static final List<StudentSeed> STUDENTS = List.of(
            new StudentSeed("20240101", "林晓雨", "计算机与大数据学院", "计算机科学与技术2401", 130),
            new StudentSeed("20240102", "张浩然", "计算机与大数据学院", "计算机科学与技术2401", 95),
            new StudentSeed("20240103", "李梓涵", "计算机与大数据学院", "软件工程2401", 118),
            new StudentSeed("20240104", "王雨桐", "计算机与大数据学院", "软件工程2401", 86),
            new StudentSeed("20240105", "陈俊杰", "计算机与大数据学院", "数据科学与大数据技术2401", 142),
            new StudentSeed("20240106", "刘思远", "计算机与大数据学院", "计算机科学与技术2402", 64),
            new StudentSeed("20240107", "赵一鸣", "计算机与大数据学院", "软件工程2402", 108),
            new StudentSeed("20240108", "孙可欣", "计算机与大数据学院", "数据科学与大数据技术2402", 77),
            new StudentSeed("20240109", "周子豪", "计算机与大数据学院", "计算机科学与技术2401", 52),
            new StudentSeed("20240110", "吴梦琪", "计算机与大数据学院", "软件工程2401", 121),
            new StudentSeed("20240111", "郑博文", "计算机与大数据学院", "软件工程2402", 43),
            new StudentSeed("20240112", "黄婉婷", "外国语学院", "英语2401", 88),
            new StudentSeed("20240113", "林嘉豪", "经济与管理学院", "市场营销2401", 61),
            new StudentSeed("20240114", "何思颖", "人文学院", "汉语言文学2401", 99),
            new StudentSeed("20240115", "罗天佑", "计算机与大数据学院", "计算机科学与技术2402", 36),
            new StudentSeed("20240116", "徐若曦", "美术学院", "视觉传达设计2401", 105),
            new StudentSeed("20240117", "马俊熙", "体育学院", "社会体育指导与管理2401", 72),
            new StudentSeed("20240118", "朱静怡", "计算机与大数据学院", "数据科学与大数据技术2401", 83),
            new StudentSeed("20240119", "高子航", "电子信息学院", "电子信息工程2401", 47),
            new StudentSeed("20240120", "谢欣怡", "外国语学院", "商务英语2401", 91)
    );

    /** 16 个活动种子 */
    public static final List<ActivitySeed> ACTIVITIES = List.of(
            new ActivitySeed("迎新志愿者招募", "志愿服务", "/uploads/cover-01.jpg", "在校门口为新生提供引导、行李搬运与咨询服务，招募热心志愿者。", "新生报到期间，学校在南门、东门设置志愿服务岗，为新生和家长提供路线指引、行李搬运、报到流程咨询等服务。\n志愿者将统一分配岗位并领取志愿者服装与矿泉水，服务时长计入志愿时长，可开具志愿服务证明。\n请提前 15 分钟到岗签到，服从现场负责老师安排，服务过程中注意防暑与安全。", "校本部南门 / 校门口志愿服务岗", "共青团闽江学院委员会", "青年志愿者协会", "陈思远", "school", 2, 8, 0, 2, 17, 0, 1, 20, 0, 60, true, "202601", 15),
            new ActivitySeed("校园歌手大赛", "文体活动", "/uploads/cover-02.jpg", "一年一度的校园歌手大赛来啦，用歌声点亮青春舞台。", "比赛分为初赛与决赛两个阶段，初赛清唱 60 秒，决赛完整演唱一首歌曲，可自带伴奏。\n报名成功后请加入选手群，比赛顺序将于赛前一天公布；观众席位有限，先到先得。\n现场设最佳人气奖，由观众扫码投票产生，欢迎同学们到场为选手加油。", "大学生活动中心 报告厅", "校团委", "校学生会文艺部", "王雅婷", "school", 8, 19, 0, 8, 21, 30, 6, 18, 0, 200, true, "202602", 20),
            new ActivitySeed("大模型与智能体前沿讲座", "学术讲座", "/uploads/cover-03.jpg", "从大语言模型到智能体，一起看看 AI 正在如何改变软件开发。", "本次讲座邀请学院人工智能方向的老师，介绍大语言模型的基本原理、智能体的典型架构，以及在教育、办公场景中的落地案例。\n讲座设置现场提问环节，参与互动的同学可获得小礼品；讲座结束后可自愿提交学习心得。\n请提前 10 分钟入场签到，讲座期间请将手机调至静音。", "图书馆 三楼报告厅", "计算机与大数据学院", "学院学生会学术部", "陈思远", "college", 4, 14, 30, 4, 16, 30, 4, 12, 0, 150, true, "202603", 10),
            new ActivitySeed("春季校园植树劳动实践", "劳动教育", "/uploads/cover-04.jpg", "在东区绿化带种下春天，体验劳动的快乐与意义。", "活动由后勤绿化师傅现场指导，讲解树苗栽种、浇水与后期养护要点。\n学校提供树苗、铁锹、手套等工具，请穿着便于劳动的服装和运动鞋，注意防晒。\n活动结束后可领取劳动教育实践记录证明，欢迎以班级为单位集体报名。", "东区绿化带", "后勤管理处", "劳动教育实践中心", "林建国", "school", 6, 9, 0, 6, 11, 30, 5, 18, 0, 80, true, "202604", 15),
            new ActivitySeed("情绪管理与压力调节工作坊", "心理健康", "/uploads/cover-05.jpg", "小班团体辅导，学会与情绪相处，为期末减压。", "工作坊采用团体辅导形式，通过情绪觉察练习、压力源梳理和放松训练，帮助同学们掌握可操作的减压方法。\n为保证效果，本场限 40 人，报名后请尽量全程参与；如需请假请提前一天联系老师。\n活动内容涉及个人感受分享，请尊重并保护同伴隐私。", "大学生心理健康教育中心 团体辅导室", "学生工作处", "心理健康教育中心", "周晓宁", "school", 3, 15, 0, 3, 17, 0, 2, 20, 0, 40, true, "202605", 12),
            new ActivitySeed("程序设计竞赛校赛", "学术讲座", "/uploads/cover-06.jpg", "ACM 赛制个人赛，选拔参加省赛的队员。", "比赛采用 ACM 赛制，时长 3 小时，共 8 道题目，支持 C/C++、Java、Python 语言。\n比赛成绩优秀者将入选校队参加省赛，请提前在比赛平台注册账号并测试环境。\n比赛期间禁止使用生成式 AI 辅助答题，一经发现取消成绩。", "计算机学院 机房 A305", "计算机与大数据学院", "ACM 集训队", "张伟", "college", 12, 9, 0, 12, 12, 0, 10, 20, 0, 120, true, "202606", 25),
            new ActivitySeed("社团招新嘉年华", "社团风采", "/uploads/cover-07.jpg", "60 余个社团集中招新，总有一个适合你。", "现场设置社团展示区、舞台表演区和报名咨询区，涵盖学术科技、文艺体育、志愿公益、创新创业四大类社团。\n到场同学可领取集章卡，集满 8 个社团印章可到服务台兑换纪念品。\n雨天活动顺延，请关注后续通知。", "青春广场", "校团委", "社团联合会", "王雅婷", "school", 0, 10, 0, 0, 18, 0, 0, 12, 0, 0, true, "202607", 8),
            new ActivitySeed("乡村支教志愿服务", "志愿服务", "/uploads/cover-08.jpg", "走进对口帮扶小学，用一节课的时间点亮孩子的世界。", "支教内容包括课业辅导、科学小实验、美术与体育活动，需要志愿者提前准备 1 课时的教学内容。\n学校统一安排车辆与午餐，出发时间为当天 7:30，请准时到达集合点。\n报名后需参加一次线上培训，并提交课程提纲，通过审核后方可成行。", "对口帮扶小学（统一乘车前往）", "校团委", "青年志愿者协会", "陈思远", "school", 15, 8, 0, 15, 18, 0, 13, 18, 0, 30, true, "202608", 30),
            new ActivitySeed("新生篮球联赛", "文体活动", "/uploads/cover-09.jpg", "以学院为单位组队参赛，赛出青春风采。", "比赛采用小组循环加淘汰赛制，每队 8-12 人，需提交参赛名单与保险信息。\n请各队自带比赛服与护具，赛前完成热身，服从裁判判罚。\n如遇天气原因无法比赛，赛程将顺延并在活动群通知。", "风雨操场 1 号篮球场", "体育教学部", "校学生会体育部", "马俊", "school", 10, 16, 0, 10, 18, 0, 8, 18, 0, 96, true, "202609", 20),
            new ActivitySeed("反诈宣传进校园", "思想引领", "/uploads/cover-10.jpg", "开学季防诈骗，守护好你的“钱袋子”。", "现场设置反诈知识展板与互动问答，扫码可参与线上答题并领取小礼品。\n重点讲解刷单返利、冒充客服、虚假兼职等高发诈骗类型，欢迎同学们到场了解。\n如遇可疑情况请及时拨打 96110 或联系辅导员。", "第一食堂门口", "保卫处", "学生安全宣传队", "黄志强", "school", 0, 11, 0, 0, 14, 0, 0, 10, 0, 0, false, "", 5),
            new ActivitySeed("图书馆整理志愿服务", "志愿服务", "/uploads/cover-11.jpg", "协助图书馆完成图书上架与书库整理。", "志愿者在图书馆老师指导下完成图书分类上架、书库整理与阅读区秩序维护。\n请保持安静，遵守图书馆管理规定，服务时长计入志愿时长。\n本次志愿服务已结束，参与同学可提交活动总结，优秀总结将在公众号展示。", "图书馆 三楼书库", "图书馆", "青年志愿者协会", "刘敏", "school", -5, 14, 0, -5, 17, 0, -7, 18, 0, 20, true, "202611", 12),
            new ActivitySeed("职业规划与求职沙龙", "实践实习", "/uploads/cover-12.jpg", "资深 HR 现场分享简历撰写与面试技巧。", "沙龙邀请企业 HR 与优秀校友，围绕简历优化、面试常见问题、实习选择等进行分享与答疑。\n现场提供一对一简历诊断名额，请携带纸质简历参加。\n活动已结束，相关课件可在活动详情页查看。", "就业指导中心 多功能厅", "学生就业指导中心", "职业生涯发展协会", "郑海燕", "school", -8, 19, 0, -8, 21, 0, -10, 18, 0, 100, true, "202612", 10),
            new ActivitySeed("校园摄影大赛", "社团风采", "/uploads/cover-13.jpg", "用镜头记录校园四季，线上投稿赢取奖品。", "本届摄影大赛主题为「光影校园」，作品需为本人原创，单幅或组图均可，组图不超过 6 张。\n投稿时请附作品标题与 100 字以内的创作说明，优秀作品将在校园文化节展出。\n参赛即视为同意学校在非商业宣传中使用作品。", "线上投稿（摄影协会公众号）", "校团委", "摄影协会", "林嘉", "school", 18, 9, 0, 18, 22, 0, 18, 20, 0, 0, false, "", 25),
            new ActivitySeed("大学生心理健康讲座", "心理健康", "/uploads/cover-14.jpg", "认识常见心理困扰，学会向身边的人求助。", "讲座围绕大学生常见的情绪困扰、人际关系与学业压力展开，介绍校内外心理求助渠道。\n现场公布心理健康教育中心预约方式，欢迎同学们关注自身与身边人的心理状态。\n讲座已结束。", "学术报告厅", "学生工作处", "心理健康教育中心", "周晓宁", "school", -12, 15, 0, -12, 17, 0, -14, 18, 0, 200, true, "202614", 10),
            new ActivitySeed("社区助老志愿服务", "志愿服务", "/uploads/cover-15.jpg", "走进学府社区，为老人提供手机教学与生活帮助。", "志愿者将两人一组进入社区，为老人讲解智能手机常用功能（挂号、打车、视频通话），并协助整理房间。\n请提前了解服务对象基本情况，服务过程中保持耐心与礼貌。\n活动提供志愿服务证明，往返交通统一安排。", "学府社区党群服务中心", "校团委", "青年志愿者协会", "陈思远", "school", 7, 9, 0, 7, 12, 0, 6, 18, 0, 40, true, "202615", 18),
            new ActivitySeed("创新创业训练营", "实践实习", "/uploads/cover-16.jpg", "从 0 到 1 打磨你的创业项目，结营可获证书。", "训练营覆盖商业模式画布、用户调研、路演表达与财务测算四个模块，由创业导师分组指导。\n学员需自带笔记本电脑，结营时以小组形式进行 5 分钟路演，优秀项目可推荐参加省级赛事。\n完成全部课程并通过考核者可获得训练营结业证书。", "创新创业学院 创客空间", "创新创业学院", "大学生创新创业协会", "黄志强", "school", 20, 9, 0, 20, 17, 0, 17, 18, 0, 50, true, "202616", 30)
    );

    /** 36 条动态种子 */
    public static final List<PostSeed> POSTS = List.of(
            new PostSeed(1, "校园日常", "今天在图书馆泡了一整天，终于把高数复习完了📚 有没有一起自习的同学？", List.of("/uploads/post-02.jpg"), 18, 320, 2, "help"),
            new PostSeed(2, "美食推荐", "三食堂新出的糖醋排骨真的绝了，15 块钱一份，肉很嫩！推荐给不知道吃什么的同学。", List.of("/uploads/post-03.jpg"), 32, 610, 3, "help"),
            new PostSeed(3, "社团招新", "百团大战现场也太热闹了吧，一上午加了三个社团的群😂", List.of("/uploads/post-07.jpg", "/uploads/cover-07.jpg"), 26, 480, 5, "normal"),
            new PostSeed(4, "摄影日常", "傍晚在教学楼拍到的晚霞，随手一拍就是壁纸级别的。", List.of("/uploads/post-01.jpg", "/uploads/post-08.jpg"), 45, 900, 6, "normal"),
            new PostSeed(5, "校园日常", "第一次穿志愿者马甲，虽然站了一整天但很充实，服务他人真的会让人开心。", List.of("/uploads/post-06.jpg"), 38, 720, 8, "normal"),
            new PostSeed(6, "学习打卡", "代码终于跑通了！！！实验室的灯还亮着，我先回宿舍了哈哈哈", List.of("/uploads/post-10.jpg"), 22, 410, 9, "normal"),
            new PostSeed(7, "运动打卡", "夜跑五公里打卡，坚持第 12 天。操场晚上人挺多的，大家都很自律。", List.of("/uploads/post-09.jpg"), 15, 260, 10, "normal"),
            new PostSeed(8, "考研上岸", "考研倒计时 200 天，今天完成了数学一整套真题，正确率比上周提高了。", List.of(), 12, 190, 11, "normal"),
            new PostSeed(9, "美食推荐", "宿舍楼下的栀子花开了，路过的时候整条路都是香的。", List.of("/uploads/post-11.jpg", "/uploads/post-08.jpg"), 28, 520, 12, "normal"),
            new PostSeed(10, "校园活动", "迎新志愿者招募开始报名啦！9 月 5 日在南门集合，有兴趣的同学可以一起。", List.of("/uploads/cover-01.jpg"), 20, 380, 13, "normal"),
            new PostSeed(11, "求职实习", "整理了一份暑期实习投递时间表，互联网大厂基本 8 月底就截止了，学弟学妹抓紧。", List.of(), 41, 860, 15, "normal"),
            new PostSeed(12, "校园日常", "宿舍四个人一起做了顿饭，番茄炒蛋永远的神。", List.of("/uploads/post-03.jpg"), 17, 300, 16, "normal"),
            new PostSeed(13, "摄影日常", "校园里的樱花开了，拍了一组照片，有没有人要原图？", List.of("/uploads/post-08.jpg", "/uploads/post-01.jpg", "/uploads/post-11.jpg"), 36, 680, 18, "help"),
            new PostSeed(14, "社团招新", "辩论社招新啦！周三晚在大学生活动中心面试，欢迎喜欢表达的你来。", List.of(), 9, 150, 20, "normal"),
            new PostSeed(15, "运动打卡", "篮球赛今天打得有点激烈，膝盖轻微扭了一下，大家运动一定记得热身。", List.of("/uploads/post-04.jpg"), 13, 240, 22, "normal"),
            new PostSeed(16, "学习打卡", "分享一个自习小技巧：用番茄钟 50 分钟 + 10 分钟休息，效率会高很多。", List.of(), 24, 420, 24, "normal"),
            new PostSeed(17, "美食推荐", "二食堂新开的麻辣烫窗口，人均 18，可以自己选菜，汤底很香。", List.of("/uploads/post-03.jpg"), 30, 560, 26, "normal"),
            new PostSeed(18, "失物招领", "在综合楼丢了一把黑色雨伞，伞柄上有一圈红色胶带，捡到的同学麻烦私信我，谢谢！", List.of(), 6, 120, 28, "lost"),
            new PostSeed(19, "校园活动", "运动会招募运动员了，我能报 100 米吗？有一起训练的吗？", List.of("/uploads/cover-17.jpg"), 11, 210, 30, "help"),
            new PostSeed(20, "考研上岸", "考研人要互相鼓励，今天分享一句：慢慢来，比较快。", List.of(), 33, 640, 34, "normal"),
            new PostSeed(21, "校园日常", "新生报到攻略整理好了：报到流程、宿舍用品清单、周边好吃的，需要的同学自取。", List.of("/uploads/cover-01.jpg"), 52, 1080, 38, "normal"),
            new PostSeed(22, "摄影日常", "摄影协会外拍活动，去了老城区扫街，出片率很高，下次活动欢迎一起。", List.of("/uploads/post-01.jpg", "/uploads/post-04.jpg"), 19, 350, 42, "normal"),
            new PostSeed(23, "求职实习", "实习第一周，mentor 人很好，每天都能学到新东西，加油！", List.of(), 27, 500, 46, "normal"),
            new PostSeed(24, "美食推荐", "最近在食堂发现了一个隐藏吃法：二食堂的米饭 + 三食堂的咖喱，绝配。", List.of("/uploads/post-03.jpg"), 21, 390, 50, "normal"),
            new PostSeed(25, "社团招新", "天文社观星活动定在周六晚上，天气好的话可以看到土星，有天文望远镜。", List.of("/uploads/post-05.jpg"), 16, 280, 55, "normal"),
            new PostSeed(26, "学习打卡", "每天背 50 个单词坚持一个月，今天翻回第一页发现全忘了……求背单词方法。", List.of(), 14, 330, 60, "help"),
            new PostSeed(27, "运动打卡", "学校健身房的器械好全，办了张卡，坚持一周三练。", List.of("/uploads/post-09.jpg"), 10, 180, 66, "normal"),
            new PostSeed(28, "校园活动", "志愿服务时长怎么查询？有同学知道吗？", List.of(), 5, 90, 70, "help"),
            new PostSeed(29, "校园日常", "室友做的生日蛋糕，虽然不是很好看但很好吃！", List.of("/uploads/post-11.jpg"), 23, 410, 76, "normal"),
            new PostSeed(30, "摄影日常", "周末去了学校的蔷薇墙打卡，人很多，建议早上八点前去。", List.of("/uploads/post-08.jpg", "/uploads/post-01.jpg"), 34, 620, 82, "normal"),
            new PostSeed(31, "考研上岸", "调剂上岸的学姐分享经验：一定提前了解导师方向，邮件要写清楚自己的优势。", List.of(), 48, 990, 90, "normal"),
            new PostSeed(32, "失物招领", "失物招领：在图书馆三楼捡到一个蓝色水杯，已交给前台。", List.of(), 8, 160, 96, "lost"),
            new PostSeed(33, "美食推荐", "学校周边的鸡公煲推荐，人均 30，分量足，适合宿舍聚餐。", List.of("/uploads/post-03.jpg"), 25, 470, 102, "help"),
            new PostSeed(34, "求职实习", "简历门诊活动报名了，老师说我的项目经历写得太虚，要量化成果。", List.of(), 17, 300, 110, "normal"),
            new PostSeed(35, "社团招新", "轮滑社今晚在广场练动作，摔了七八次终于会了转圈，疼但快乐。", List.of("/uploads/post-07.jpg"), 20, 360, 118, "normal"),
            new PostSeed(36, "学习打卡", "期末周图书馆占座太难了，有没有推荐的自习地点？", List.of(), 29, 540, 126, "help")
    );

    /** 4 个私信会话种子 */
    public static final List<ChatSeed> CHATS = List.of(
            new ChatSeed("20240102", List.of(
                    new ChatMessageSeed(true, "你好，看到你在动态里说出了迎新志愿者的事，还能报名吗？", 30),
                    new ChatMessageSeed(false, "可以的，报名截止到明天晚上，活动详情页就能报～", 29),
                    new ChatMessageSeed(true, "好的好的，已经报名了，到时候一起吗？", 28),
                    new ChatMessageSeed(false, "好呀，我们约在南门见，8 点集合。", 27)
            )),
            new ChatSeed("20240103", List.of(
                    new ChatMessageSeed(true, "你动态里说的三食堂糖醋排骨是哪个窗口呀？", 20),
                    new ChatMessageSeed(false, "三食堂二楼最右边那个窗口，中午 11 点半就有～", 19),
                    new ChatMessageSeed(true, "收到，明天去尝尝！", 18)
            )),
            new ChatSeed("20240105", List.of(
                    new ChatMessageSeed(false, "同学你好，我是摄影协会的，看到你的晚霞照片拍得很好，有兴趣加入我们吗？", 12),
                    new ChatMessageSeed(true, "真的吗？我很感兴趣，社团招新那天我去现场看看。", 11),
                    new ChatMessageSeed(false, "好呀，我们在青春广场 23 号摊位，等你来～", 10)
            )),
            new ChatSeed("20240106", List.of(
                    new ChatMessageSeed(true, "你好，我在综合楼丢了一把黑色雨伞，你动态里说捡到伞了吗？", 6),
                    new ChatMessageSeed(false, "捡到一把，伞柄上有红色胶带，是你的吗？", 5),
                    new ChatMessageSeed(false, "我在图书馆一楼服务台，你方便的时候来拿～", 4)
            ))
    );

    /** 8 条演示学生通知种子 */
    public static final List<NotificationSeed> NOTIFICATIONS = List.of(
            new NotificationSeed("activity", "报名成功", "你已成功报名「迎新志愿者招募」，活动将于 2 天后 8:00 在校门口集合，请提前 10 分钟到场。", 0, null, false),
            new NotificationSeed("social", "收到新的点赞", "张浩然点赞了你的动态：今天在图书馆泡了一整天……", null, 0, true),
            new NotificationSeed("social", "收到新的评论", "李梓涵评论了你的动态：同求一起自习！", null, 0, false),
            new NotificationSeed("system", "问卷待填写", "「社团需求与兴趣调研」正在收集意见，填写约需 1 分钟。", null, null, false),
            new NotificationSeed("activity", "活动即将开始", "你报名的「校园歌手大赛」将于 6 天后 19:00 开始，请留意活动通知。", 1, null, true),
            new NotificationSeed("activity", "积分到账", "参与活动获得 15 积分，当前积分 130，可前往积分商城兑换文创产品。", 0, null, false),
            new NotificationSeed("social", "评论收到回复", "陈俊杰回复了你的评论：我也想知道，蹲一个答案。", null, 0, false),
            new NotificationSeed("system", "欢迎加入校园圈", "完善个人资料、发布第一条动态，就能获得 5 积分奖励哦～", null, null, false)
    );
}
