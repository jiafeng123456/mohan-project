package com.example.mohanproject.infrastructure.utils;

import com.google.common.base.Strings;
import com.google.common.base.Throwables;
import lombok.extern.slf4j.Slf4j;
import org.springframework.util.StringUtils;

import java.sql.Timestamp;
import java.text.DateFormat;
import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAccessor;
import java.time.temporal.WeekFields;
import java.util.*;
import java.util.regex.Pattern;


@Slf4j
public class DateTimeUtils {

    public static final String FORMATTER_YYYYMM = "yyyyMM";
    public static final String FORMATTER_YYYY_MM_DD = "yyyy-MM-dd";
    public static final String FORMATTER_MMDD = "MMdd";
    public static final String FORMATTER_YYYY_MM_DD_HH_MM = "yyyy-MM-dd HH:mm";
    public static final String FORMATTER_YYYY_MM_DD_HH_MM_SS = "yyyy-MM-dd HH:mm:ss";
    public static final String FORMATTER_HH_MM_SS = "HH:mm:ss";
    public static final DateTimeFormatter timeFormat =
            DateTimeFormatter.ofPattern(FORMATTER_YYYY_MM_DD_HH_MM_SS).withZone(ZoneId.systemDefault());
    public static final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern(FORMATTER_YYYY_MM_DD).withZone(ZoneId.systemDefault());
    private static final LocalDateTime FOREVER_LOCAL_DATE_TIME = LocalDateTime.of(9999, 12, 31, 23, 59, 59);
    private static final Date FOREVER_DATE = Date
            .from(FOREVER_LOCAL_DATE_TIME.atZone(ZoneId.systemDefault()).toInstant());
    private static final DateTimeFormatter chinaDateFormat =
            DateTimeFormatter.ofPattern("yyyy年MM月dd日").withZone(ZoneId.systemDefault());

    private static final DateTimeFormatter chinaSimpleDateFormat =
            DateTimeFormatter.ofPattern("MM月dd日").withZone(ZoneId.systemDefault());

    private static final String ZERO_DATE = "2016-01-01";

    private static final String ZERO_TIME = "2016-01-01 00:00:00";

    // 预定义常见时间格式模式
    private static final List<DateTimeFormatter> FORMATTERS = Arrays.asList(
            // 日期格式
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("yyyyMMdd"),

            // 时间格式
            DateTimeFormatter.ISO_LOCAL_TIME,
            DateTimeFormatter.ofPattern("HH:mm"),
            DateTimeFormatter.ofPattern("HH:mm:ss"),
            DateTimeFormatter.ofPattern("h:mm a", Locale.US),
            DateTimeFormatter.ofPattern("h:mm:ss a", Locale.US),

            // 日期时间格式
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm"),
            DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm"),
            DateTimeFormatter.ofPattern("MM/dd/yyyy HH:mm:ss"),

            // 带时区的格式
            DateTimeFormatter.ISO_OFFSET_DATE_TIME,
            DateTimeFormatter.ISO_ZONED_DATE_TIME,
            DateTimeFormatter.RFC_1123_DATE_TIME
    );

    // 用于快速判断的正则表达式
    private static final Pattern DATE_PATTERN = Pattern.compile(
            "^(\\d{4}[-/]?\\d{1,2}[-/]?\\d{1,2}|\\d{1,2}[-/]?\\d{1,2}[-/]?\\d{4}).*$");
    private static final Pattern TIME_PATTERN = Pattern.compile(
            "^.*(\\d{1,2}:\\d{2}(:\\d{2})?|\\d{1,2}\\s*[ap]m).*$", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIMESTAMP_PATTERN = Pattern.compile("^\\d{10,13}$");

    /**
     * 判断字符串是否表示时间
     */
    public static boolean isDateTime(String input) {
        if (input == null || input.trim().isEmpty()) {
            return false;
        }

        input = input.trim();

        // 快速判断：时间戳格式
        if (TIMESTAMP_PATTERN.matcher(input).matches()) {
            return true;
        }

        // 快速判断：包含日期或时间模式
        if (!DATE_PATTERN.matcher(input).matches() && !TIME_PATTERN.matcher(input).matches()) {
            return false;
        }

        // 尝试使用预定义格式解析
        return tryParseWithFormatters(input) != null;
    }

    /**
     * 将字符串转换为指定格式的时间字符串
     * @param input 输入字符串
     * @param targetFormat 目标格式，例如 "yyyy-MM-dd HH:mm:ss"
     * @return 转换后的字符串，失败返回null
     */
    public static String convertToFormat(String input, String targetFormat) {
        if (!isDateTime(input)) {
            return null;
        }

        TemporalAccessor temporal = tryParseWithFormatters(input);
        if (temporal == null) {
            temporal = tryParseTimestamp(input);
        }

        if (temporal != null) {
            DateTimeFormatter targetFormatter = DateTimeFormatter.ofPattern(targetFormat);
            try {
                // 尝试格式化为目标格式
                if (temporal instanceof ZonedDateTime) {
                    return targetFormatter.format((ZonedDateTime) temporal);
                } else if (temporal instanceof LocalDateTime) {
                    return targetFormatter.format((LocalDateTime) temporal);
                } else if (temporal instanceof LocalDate) {
                    return targetFormatter.format((LocalDate) temporal);
                } else if (temporal instanceof LocalTime) {
                    return targetFormatter.format((LocalTime) temporal);
                }
            } catch (Exception e) {
                return null;
            }
        }

        return null;
    }

    /**
     * 尝试使用预定义格式解析字符串
     */
    private static TemporalAccessor tryParseWithFormatters(String input) {
        for (DateTimeFormatter formatter : FORMATTERS) {
            try {
                return formatter.parseBest(input,
                        ZonedDateTime::from,
                        LocalDateTime::from,
                        LocalDate::from,
                        LocalTime::from);
            } catch (DateTimeParseException e) {
                // 尝试下一个格式
            }
        }
        return null;
    }

    /**
     * 尝试解析时间戳
     */
    private static TemporalAccessor tryParseTimestamp(String input) {
        try {
            long timestamp = Long.parseLong(input);
            // 判断是秒级还是毫秒级时间戳
            if (timestamp < 10000000000L) { // 小于2001-09-09
                return Instant.ofEpochSecond(timestamp).atZone(ZoneId.systemDefault());
            } else {
                return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault());
            }
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static void main(String[] args) {
        String time1 = "08:08:08";
        String time2 = "2020/12/12 08:08:08";
        String time3 = "2020/12/12";
        List<String> testCases = Arrays.asList(
                "2025-06-27",
                "06/27/2025",
                "27/06/2025",
                "20250627",
                "2025-06-27 14:30:00",
                "2025-06-27T14:30:00",
                "27 Jun 2025",
                "1687852200",  // 秒级时间戳
                "1687852200000",  // 毫秒级时间戳
                "not a date",
                "08:08:08",
                "2020/12/12",
                "2020/12/12 08:08:08"
        );

        for (String test : testCases) {
            if (isDateTime(test)) {
                String converted = convertToFormat(test, "yyyy-MM-dd HH:mm:ss");
                System.out.println(test + " → " + converted);
                String converted1 = convertToFormat(test, "yyyy-MM-dd");
                System.out.println(test + " → " + converted1);
                String converted2 = convertToFormat(test, "HH:mm:ss");
                System.out.println(test + " → " + converted2);
            } else {
                System.out.println(test + " → 不是时间格式");
            }
        }
    }

    /**
     * 获取指时间的当天开始时间戳
     *
     * @return 当天开始时间戳(毫秒)
     */
    public static long getStartTimeOf(LocalDateTime dateTime) {
        dateTime = Objects.isNull(dateTime) ? LocalDateTime.now() : dateTime;
        LocalDateTime start = LocalDateTime
                .of(dateTime.getYear(), dateTime.getMonth(), dateTime.getDayOfMonth(), 0, 0, 0);
        return Timestamp.valueOf(start).getTime();
    }

    /**
     * 获取指时间的当天结束时间戳
     *
     * @return 当天结束时间戳
     */
    public static long getEndTimeOf(LocalDateTime dateTime) {
        dateTime = Objects.isNull(dateTime) ? LocalDateTime.now() : dateTime;
        LocalDateTime end = LocalDateTime
                .of(dateTime.getYear(), dateTime.getMonth(), dateTime.getDayOfMonth(), 23, 59, 59);
        return Timestamp.valueOf(end).getTime();
    }

    public static Date getForeverDate() {
        return FOREVER_DATE;
    }

    public static Date now() {
        return new Date();
    }

    /**
     * 字符串转为日期类型
     *
     * @param strDate 日期字符串
     * @return 日期
     */
    public static Date strToDate(String strDate) {
        if (Strings.isNullOrEmpty(strDate)) {
            return null;
        }
        return strToDate(strDate, null);
    }

    /**
     * 字符串转为日期类型
     *
     * @param strDate 日期字符串
     * @param pattern 日期格式，默认为yyyy-MM-dd HH:mm:ss
     * @return 日期
     */
    public static Date strToDate(String strDate, String pattern) {
        if (StringUtils.isEmpty(pattern)) {
            pattern = FORMATTER_YYYY_MM_DD_HH_MM_SS;
        }
        SimpleDateFormat formatter = new SimpleDateFormat(pattern);
        ParsePosition pos = new ParsePosition(0);
        return formatter.parse(strDate, pos);
    }

    /**
     * 日期转字符串
     *
     * @param date 日期
     * @return str
     */
    public static String dateToStr(Date date) {
        return dateToStr(date, null);
    }

    /**
     * 日期转字符串
     *
     * @param date    日期
     * @param pattern 默认: yyyy-MM-dd HH:mm:ss
     */
    public static String dateToStr(Date date, String pattern) {
        if (Objects.isNull(date)) {
            return null;
        }
        if (StringUtils.isEmpty(pattern)) {
            pattern = FORMATTER_YYYY_MM_DD_HH_MM_SS;
        }
        SimpleDateFormat formatter = new SimpleDateFormat(pattern);
        return formatter.format(date);
    }

    public static String getCurrentYear() {
        return LocalDate.now().getYear() + "";
    }

    /**
     * String 转 Date
     */
    public static Date parseToDate(String text) {

        String dateString = fixDateTimeString(text);
        LocalDateTime localDateTime = LocalDateTime.parse(dateString, timeFormat);
        Instant instant = localDateTime.atZone(ZoneId.systemDefault()).toInstant();
        return Date.from(instant);
    }

    /**
     * Date 转 String
     */
    public static String formatDate(Date date) {

        return format(timeFormat, date);
    }

    public static String formatByLocalDateFormat(Date date) {

        return format(dateFormat, date);
    }

    public static String formatByChinaDateFormat(Date date) {

        return format(chinaDateFormat, date);
    }

    public static String formatByChinaSimpleDateFormat(Date date) {

        return format(chinaSimpleDateFormat, date);
    }

    /**
     * 补全时间格式
     */
    public static String fixDateTimeString(String dateString) {

        if (org.apache.commons.lang3.StringUtils.isBlank(dateString)) {
            return ZERO_TIME;
        }
        dateString = dateString.trim();
        if ("null".equals(dateString) || "undefined".equals(dateString)) {
            return ZERO_TIME;
        }
        int length = dateString.length();
        if (length >= ZERO_TIME.length()) {
            return dateString.substring(0, ZERO_TIME.length());
        }
        String substring = ZERO_TIME.substring(length, ZERO_TIME.length());
        return dateString + substring;
    }

    /**
     * 补全时间格式
     */
    public static String fixDateString(String dateString) {

        if (org.apache.commons.lang3.StringUtils.isBlank(dateString)) {
            return ZERO_DATE;
        }
        dateString = dateString.trim();
        if ("null".equals(dateString) || "undefined".equals(dateString)) {
            return ZERO_DATE;
        }
        int length = dateString.length();
        if (length >= ZERO_DATE.length()) {
            return dateString.substring(0, ZERO_DATE.length());
        }
        String substring = ZERO_DATE.substring(length, ZERO_DATE.length());
        return dateString + substring;
    }

    /**
     * 获得一天的开始 00:00:00
     */
    public static Date getStartOfDay(Date date) {

        if (date == null) {
            return null;
        }
        LocalDate localDate = toLocalDate(date);
        LocalDateTime localDateTime = localDate.atStartOfDay();
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获得一天的结束 23:59:59.999999999
     */
    public static Date getEndOfDay(Date date) {

        if (date == null) {
            return null;
        }
        LocalDate localDate = toLocalDate(date);
        LocalDateTime localDateTime = LocalDateTime.of(localDate, LocalTime.MAX);
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获得一天的开始 yyyy-MM-dd 00:00:00
     */
    public static Date getFixedDate2StartOfDay(String dateTime) {

        if (Strings.isNullOrEmpty(dateTime)) {
            return null;
        }
        LocalDate localDate = toLocalDate(strToDate(dateTime));
        if (Objects.nonNull(localDate)) {
            LocalDateTime localDateTime = localDate.atStartOfDay();
            return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
        }
        return null;
    }

    /**
     * 获得一天的结束 yyyy-MM-dd 23:59:59.999999999
     */
    public static Date getFixedDate2EndOfDay(String dateTime) {
        if (Strings.isNullOrEmpty(dateTime)) {
            return null;
        }
        LocalDate localDate = toLocalDate(strToDate(dateTime));
        LocalDateTime localDateTime = LocalDateTime.of(localDate, LocalTime.MAX);
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 获得指定时间分钟差
     *
     * @param beforeTime 开始时间 若为空，则为当前时间
     * @param afterTime  结束时间 不能为空
     * @return 分钟差
     */
    public static long getMinuteDifference(String beforeTime, String afterTime) {

        LocalDateTime time;
        if (org.apache.commons.lang3.StringUtils.isBlank(beforeTime)) {
            time = LocalDateTime.now();
        } else {
            time = toLocalDateTime(parseToDate(beforeTime));
        }
        return ChronoUnit.MINUTES.between(time, toLocalDateTime(parseToDate(afterTime))) + 1;
    }

    /**
     * 获得指定时间与当前时间差
     *
     * @param beforeTime 开始时间 若为空，则为当前时间
     * @param afterTime  结束时间 不能为空
     * @return 天数差
     */
    public static long getDayDifference(String beforeTime, String afterTime) {

        LocalDate time;
        if (org.apache.commons.lang3.StringUtils.isBlank(beforeTime)) {
            time = LocalDate.now();
        } else {
            time = toLocalDate(parseToDate(beforeTime));
        }
        return ChronoUnit.DAYS.between(time, toLocalDate(parseToDate(afterTime)));
    }

    public static long getDayBetween(Date startDate, Date endDate){
        if (Objects.isNull(startDate) || Objects.isNull(endDate)){
            return 0;
        }
        return ChronoUnit.DAYS.between(toLocalDate(startDate), toLocalDate(endDate));
    }

    public static int getYear(Date date) {

        if (date == null) {
            return 0;
        }
        LocalDate localDate = toLocalDate(date);
        return localDate.getYear();
    }

    public static int getWeek(Date date) {

        if (date == null) {
            return 0;
        }
        LocalDate localDate = toLocalDate(date);
        WeekFields weekFields = WeekFields.of(Locale.getDefault());
        return localDate.get(weekFields.weekOfWeekBasedYear());
    }

    public static String getDateTimeMD() {
        return dateFormat.format(Instant.now());
    }

    public static String secondTime(long millis) {
        return dateFormat.format(Instant.ofEpochMilli(millis));
    }

    public static String getDateTime() {
        return timeFormat.format(Instant.now());
    }

    /**
     * 需要判断的时间（yyyy-MM-dd HH:mm:ss）
     *
     * @param text 例：2017-01-01 01:01:01
     * @return true 大于当前时间；false 小于当前时间；
     * @author baiban
     */
    public static boolean timeIsOver(String text) {

        text = fixDateTimeString(text);
        LocalDateTime localDateTime = LocalDateTime.parse(text, timeFormat);
        LocalDateTime nowTime = LocalDateTime.now();
        return localDateTime.isAfter(nowTime);
    }

    /**
     * 增加多少天
     *
     * @param days 例：1,2,3,4,5,6,7
     * @return 时间字符串
     * @author baiban
     */
    public static String addDays(int days, DateTimeFormatter formatter) {

        LocalDateTime nowTime = LocalDateTime.now();
        LocalDateTime localDateTime = nowTime.plusDays(days);
        return localDateTime.format(formatter);
    }

    /**
     * 居于当前时间减去多少天
     *
     * @param days 例：1,2,3,4,5,6,7
     * @return date
     * @author 白起
     */
    public static Date minusDaysAtNow(int days) {

        LocalDateTime nowTime = LocalDateTime.now();
        LocalDateTime localDateTime = nowTime.minusDays(days);

        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 居于当前时间减去多少天
     *
     * @param hours 例：1,2,3,4,5,6,7
     * @return date
     * @author 一鸣
     */
    public static Date minusHoursAtNow(int hours) {
        LocalDateTime nowTime = LocalDateTime.now();
        LocalDateTime localDateTime = nowTime.minusHours(hours);
        return Date.from(localDateTime.atZone(ZoneId.systemDefault()).toInstant());
    }

    /**
     * 时间按日叠加
     */
    public static Date dateMinusDays(Date date, int days) {
        LocalDateTime localDateTime = toLocalDateTime(date);
        if (Objects.nonNull(localDateTime)) {
            return Date.from(localDateTime.minusDays(days).atZone(ZoneId.systemDefault()).toInstant());
        }
        return null;
    }

    /**
     * 根据日期获取星期
     *
     * @param date 指定日期
     * @return 星期数
     */
    public static String covertWeekName(LocalDate date) {

        String weekName;
        switch (date.getDayOfWeek()) {
            case MONDAY:
                weekName = "一";
                break;
            case TUESDAY:
                weekName = "二";
                break;
            case WEDNESDAY:
                weekName = "三";
                break;
            case THURSDAY:
                weekName = "四";
                break;
            case FRIDAY:
                weekName = "五";
                break;
            case SATURDAY:
                weekName = "六";
                break;
            default:
                weekName = "日";
                break;
        }
        return weekName;
    }

    /**
     * 判断指定时间段是否为同一天
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return true - 同一天 false - 跨天
     */
    public static Boolean isSameDay(Date start, Date end) {

        if (start == null || end == null) {
            return Boolean.FALSE;
        }
        LocalDate startDate = toLocalDate(start);
        LocalDate endDate = toLocalDate(end);
        return startDate.equals(endDate);
    }

    /**
     * 判断指定结束时间是否大于开始时间
     *
     * @param start 开始时间
     * @param end   结束时间
     * @return true - 大于 false - 小于等于
     */
    public static Boolean isGreaterThan(Date start, Date end) {

        if (start == null || end == null) {
            return Boolean.FALSE;
        }
        LocalDateTime startTime = toLocalDateTime(start);
        LocalDateTime endTime = toLocalDateTime(end);
        return endTime.isAfter(startTime);
    }

    public static Boolean isNowBetween(Date start, Date end) {
        if (start == null || end == null) {
            return Boolean.FALSE;
        }
        LocalDateTime startTime = toLocalDateTime(start);
        LocalDateTime endTime = toLocalDateTime(end);
        LocalDateTime now = toLocalDateTime(new Date());
        return now.isAfter(startTime) && now.isBefore(endTime);
    }

    /**
     *
     */
    private static String format(DateTimeFormatter formatter, Date date) {

        if (date == null) {
            return "";
        }
        return formatter.format(toLocalDateTime(date));
    }

    private static LocalDateTime toLocalDateTime(Date date) {

        if (date == null) {
            return null;
        }
        Instant instant = date.toInstant();
        return instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
    }

    private static LocalDate toLocalDate(Date date) {

        if (date == null) {
            return null;
        }
        Instant instant = date.toInstant();
        return instant.atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * @param str 传递的日期字符串
     * @Description:日期转换，将接口返回的20180524转为2018-05-24
     */
    public static String dateConvertion(String str) {
        if (str == null) {
            return null;
        }
        Date parse = null;
        String dateString = "";
        try {
            parse = new SimpleDateFormat("yyyyMMdd").parse(str);
            dateString = new SimpleDateFormat(FORMATTER_YYYY_MM_DD).format(parse);
        } catch (Exception e) {
            dateString = null;
        }

        return dateString;
    }

    /**
     * @param str 传递的日期字符串
     * @Description:日期转换，将yyyy-MM-dd转为yyyyMMdd
     */
    public static String StringToDate(String str) {
        if (str == null) {
            return null;
        }
        Date parse = null;
        String dateString = "";
        try {
            parse = new SimpleDateFormat(FORMATTER_YYYY_MM_DD).parse(str);
            dateString = new SimpleDateFormat("yyyyMMdd").format(parse);
        } catch (Exception e) {
            dateString = null;
        }
        return dateString;
    }

    /**
     * 13位String型的时间戳转换为String(yyyy-MM-dd)
     *
     * @param time
     * @return
     */
    public static String timestampToString(String time) {
        Timestamp ts = new Timestamp(Long.parseLong(time));
        String tsStr = "";
        DateFormat dateFormat = new SimpleDateFormat(FORMATTER_YYYY_MM_DD);
        try {
            tsStr = dateFormat.format(ts);
        } catch (Exception e) {
            tsStr = null;
        }
        return tsStr;
    }

    // 年月日比较
    public static Boolean isBefore(String time1, String time2){
        // 定义日期格式
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern(FORMATTER_YYYY_MM_DD);

        // 将字符串转换为 LocalDate 对象
        LocalDate date1 = LocalDate.parse(time1, formatter);
        LocalDate date2 = LocalDate.parse(time2, formatter);

        // 比较日期
        if (date1.isBefore(date2)) {
            // time1 早于 time2
            return true;
        }
        return false;
    }

    public static boolean isValidDate(String input, String format) {
        if (input == null || format == null) {
            return false;
        }

        try {
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern(format);

            // 根据格式判断可能的类型
            if (format.contains("y") || format.contains("Y")) {
                // 包含年 -> 可能是日期或日期时间
                if (format.contains("H") || format.contains("h") || format.contains("a")) {
                    // 包含时 -> 日期时间
                    LocalDateTime.parse(input, formatter);
                } else {
                    // 只有日期
                    LocalDate.parse(input, formatter);
                }
            } else if (format.contains("H") || format.contains("h") || format.contains("a")) {
                // 不包含年，但包含时 -> 只有时间
                LocalTime.parse(input, formatter);
            } else {
                // 格式不包含年或时，无法判断
                return false;
            }

            return true;
        } catch (DateTimeParseException e) {
            log.warn("DateTimeUtils#isValidDate, isValidDate error , input:{}, format:{}, info:{}", input, format, Throwables.getStackTraceAsString(e));
            return false;
        }
    }

    public static Date convertToDate(LocalDateTime localDateTime) {
        if (Objects.isNull(localDateTime)){
            return null;
        }
        // 使用系统默认时区将 LocalDateTime 转换为 ZonedDateTime
        ZonedDateTime zonedDateTime = localDateTime.atZone(ZoneId.systemDefault());

        // 将 ZonedDateTime 转换为 Instant
        Instant instant = zonedDateTime.toInstant();

        // 通过 Instant 创建 Date 对象
        return Date.from(instant);
    }

    /**
     * 计算当前时间减去指定的年月日（兼容0值），返回Date类型
     * @param years 要减去的年数（0表示不减）
     * @param months 要减去的月数（0表示不减）
     * @param days 要减去的天数（0表示不减）
     * @return 计算后的Date对象
     */
    public static Date minusDate(int years, int months, int days) {
        // 获取当前时间
        LocalDateTime now = LocalDateTime.now();

        // 处理年（0则不减去）
        if (years != 0) {
            now = now.minus(years, ChronoUnit.YEARS);
        }

        // 处理月（0则不减去）
        if (months != 0) {
            now = now.minus(months, ChronoUnit.MONTHS);
        }

        // 处理日（0则不减去）
        if (days != 0) {
            now = now.minus(days, ChronoUnit.DAYS);
        }

        // 转换为java.util.Date类型
        return Date.from(now.atZone(ZoneId.systemDefault()).toInstant());
    }
}
