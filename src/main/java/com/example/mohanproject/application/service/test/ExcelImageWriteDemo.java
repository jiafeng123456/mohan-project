package com.example.mohanproject.application.service.test;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;

public class ExcelImageWriteDemo {
    // 常量：单位转换（1 像素 ≈ 9525 EMU；1 点（pt）≈ 1.333 像素）
    private static final int EMU_PER_PIXEL = 9525;
    private static final float PIXEL_PER_POINT = 1.333f;
    // 图片固定尺寸（像素）
    private static final int TARGET_IMAGE_WIDTH_PX = 150;
    private static final int TARGET_IMAGE_HEIGHT_PX = 100;
    // 额外边距（像素）：文字与图片之间、图片与单元格底部的间距
    private static final int EXTRA_MARGIN_PX = 10;

    public static void main(String[] args) {
        // 1. 创建 Excel 工作簿和工作表
        XSSFWorkbook workbook = new XSSFWorkbook();
        XSSFSheet sheet = workbook.createSheet("图片自适应多行文字测试");

        // 2. 写入多行文字内容（行数不确定，可随意修改文字长度测试自适应）
        // 测试文字：多行（自动换行），行数随文字长度变化
        String multiLineText = "小米14 Pro\n骁龙8 Gen3 处理器\n2K 120Hz 曲面屏\n5000 万像素徕卡主摄\n4820mAh 大电池";
        writeMultiLineTextContent(sheet, multiLineText);

        // 3. 插入图片：自适应多行文字，自动下移到文字下方
        int targetCellRow = 1; // 目标单元格行索引（0 开始，第 2 行）
        int targetCellCol = 1; // 目标单元格列索引（0 开始，第 2 列）
        try {
            insertImageAutoAdaptMultiLineText(sheet, workbook, "/Users/zcy1/Documents/workspace/personal/mohan-project/src/main/resources/订婚布置.jpg", targetCellRow, targetCellCol, multiLineText);
        } catch (IOException e) {
            e.printStackTrace();
        }

        // 4. 保存 Excel 文件
        try (FileOutputStream outputStream = new FileOutputStream("4excel_image_auto_adapt_multi_line.xlsx")) {
            workbook.write(outputStream);
            System.out.println("Excel 文件生成成功，图片自适应多行文字，未遮挡！");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    /**
     * 写入多行文字内容，开启单元格自动换行，为自适应做准备
     * @param sheet Excel 工作表
     * @param multiLineText 多行文字内容
     */
    private static void writeMultiLineTextContent(XSSFSheet sheet, String multiLineText) {
        // 第一行：标题
        XSSFRow row0 = sheet.createRow(0);
        XSSFCell cell00 = row0.createCell(0);
        cell00.setCellValue("商品信息表");
        sheet.addMergedRegion(new CellRangeAddress(0, 0, 0, 3));
        setCellStyle(sheet, cell00, true);

        // 第二行：目标单元格（多行文字，自动换行，后续插入图片）
        XSSFRow targetRow = sheet.createRow(1);
        XSSFCell targetCell = targetRow.createCell(1); // 目标单元格：第 2 行第 2 列
        targetCell.setCellValue(multiLineText); // 写入多行文字（含 \n 或自动换行）

        // 其他辅助文字（第 2 行第 0 列）
        XSSFCell helperCell = targetRow.createCell(0);
        helperCell.setCellValue("商品详情：");
        setCellStyle(sheet, helperCell, false);

        // 关键：设置目标单元格样式（开启自动换行，文字靠上对齐）
        XSSFCellStyle targetCellStyle = sheet.getWorkbook().createCellStyle();
        XSSFFont font = sheet.getWorkbook().createFont();
        font.setFontName("微软雅黑");
        font.setFontHeightInPoints((short) 12);
        targetCellStyle.setFont(font);
        targetCellStyle.setAlignment(HorizontalAlignment.LEFT);
        targetCellStyle.setVerticalAlignment(VerticalAlignment.TOP);
        targetCellStyle.setWrapText(true); // 开启自动换行（核心，处理多行文字）
        targetCell.setCellStyle(targetCellStyle);

        // 调整列宽：适配文字换行和图片宽度
        sheet.setColumnWidth(0, 20 * 256);
        sheet.setColumnWidth(1, (TARGET_IMAGE_WIDTH_PX / 5) * 256); // 图片列宽适配图片宽度
    }

    /**
     * 计算多行文字的实际占用高度（像素），自适应行数变化
     * @param sheet Excel 工作表
     * @param cell 目标单元格（含多行文字）
     * @return 文字实际占用高度（像素）
     */
    private static float calculateMultiLineTextHeight(XSSFSheet sheet, XSSFCell cell) {
        XSSFRow row = cell.getRow();
        XSSFCellStyle style = cell.getCellStyle();
        XSSFFont font = style.getFont();

        // 1. 获取字体大小（单位：点 pt）
        short fontHeightInPoints = font.getFontHeightInPoints();
        if (fontHeightInPoints == 0) {
            fontHeightInPoints = 12; // 默认字体大小 12pt
        }

        // 2. 计算单行文字高度（像素）= 字体大小 * 像素/点 比例
        float singleLineTextHeightPx = fontHeightInPoints * PIXEL_PER_POINT;

        // 3. 获取单元格文字内容，拆分实际行数（考虑自动换行）
        String cellText = cell.getStringCellValue();
        if (cellText == null || cellText.isEmpty()) {
            return singleLineTextHeightPx; // 空单元格，返回单行高度
        }

        // 4. 计算自动换行后的实际行数（核心：适配不确定行数）
        // 4.1 获取单元格列宽（单位：256 个字符宽度，转换为像素）
        int columnWidthUnits = sheet.getColumnWidth(cell.getColumnIndex());
        float columnWidthPx = (columnWidthUnits / 256f) * 8; // 1 个字符宽度 ≈ 8 像素（微软雅黑）

        // 4.2 计算每行可容纳的字符数，拆分总行数
        float charsPerLine = columnWidthPx / (singleLineTextHeightPx * 0.5f); // 字符宽度 ≈ 字体高度的 0.5 倍
        if (charsPerLine <= 0) {
            charsPerLine = 20; // 默认每行 20 个字符
        }

        // 4.3 拆分文字为实际行数（含 \n 手动换行 + 自动换行）
        String[] manualLines = cellText.split("\n"); // 先拆分手动换行
        int totalLines = 0;
        for (String manualLine : manualLines) {
            // 计算每个手动换行后的行，需要自动换行的行数
            int autoLines = (int) Math.ceil(manualLine.length() / charsPerLine);
            totalLines += Math.max(1, autoLines); // 至少 1 行
        }

        // 5. 计算文字总高度（像素）= 单行高度 * 总行数 + 行间距（少量边距）
        return totalLines * singleLineTextHeightPx + (totalLines - 1) * 2; // 行间距 2 像素
    }

    /**
     * 插入图片到指定单元格，自适应多行文字，自动下移到文字下方无遮挡
     * @param sheet Excel 工作表
     * @param workbook Excel 工作簿
     * @param imagePath 图片路径
     * @param targetRow 目标单元格行索引（0 开始）
     * @param targetCol 目标单元格列索引（0 开始）
     * @param multiLineText 多行文字内容
     * @throws IOException 读取图片异常
     */
    private static void insertImageAutoAdaptMultiLineText(XSSFSheet sheet, XSSFWorkbook workbook,
                                                          String imagePath, int targetRow, int targetCol,
                                                          String multiLineText) throws IOException {
        // 1. 获取目标单元格，计算多行文字的实际高度（核心：自适应行数）
        XSSFCell targetCell = sheet.getRow(targetRow).getCell(targetCol);
        float textActualHeightPx = calculateMultiLineTextHeight(sheet, targetCell);

        // 2. 动态调整目标单元格行高（容纳文字 + 图片 + 边距）
        float totalRowHeightPx = textActualHeightPx + TARGET_IMAGE_HEIGHT_PX + 2 * EXTRA_MARGIN_PX;
        sheet.getRow(targetRow).setHeightInPoints(totalRowHeightPx / PIXEL_PER_POINT); // 行高单位：点 pt

        // 3. 读取图片文件
        File imageFile = new File(imagePath);
        if (!imageFile.exists()) {
            System.out.println("图片文件不存在！请检查图片路径是否正确");
            return;
        }
        FileInputStream fis = new FileInputStream(imageFile);
        byte[] imageBytes = new byte[(int) imageFile.length()];
        fis.read(imageBytes);
        fis.close();

        // 4. 向工作簿添加图片（PNG 格式，JPG 替换为 Workbook.PICTURE_TYPE_JPEG）
        int pictureIndex = workbook.addPicture(imageBytes, Workbook.PICTURE_TYPE_PNG);

        // 5. 创建绘图对象和锚点
        XSSFDrawing drawing = sheet.createDrawingPatriarch();
        XSSFClientAnchor anchor = new XSSFClientAnchor();

        // 6. 绑定单个目标单元格（起始/结束行列一致）
        anchor.setCol1(targetCol);
        anchor.setRow1(targetRow);
        anchor.setCol2(targetCol);
        anchor.setRow2(targetRow);

        // 7. 动态配置图片偏移和固定尺寸（核心：根据文字高度自适应偏移）
        // dx1：水平偏移量（设为 0，紧贴单元格左侧）
        anchor.setDx1(0);
        // dy1：垂直偏移量（= 文字实际高度 + 边距，转 EMU，精准下移到文字下方）
        anchor.setDy1((int) ((textActualHeightPx + EXTRA_MARGIN_PX) * EMU_PER_PIXEL));
        // dx2：图片宽度（固定尺寸，转 EMU）
        anchor.setDx2(TARGET_IMAGE_WIDTH_PX * EMU_PER_PIXEL);
        // dy2：图片垂直结束位置（= 文字高度 + 边距 + 图片高度，转 EMU，确保图片完整）
        anchor.setDy2((int) ((textActualHeightPx + EXTRA_MARGIN_PX + TARGET_IMAGE_HEIGHT_PX) * EMU_PER_PIXEL));

        // 8. 配置图片随单元格移动（避免后续调整单元格时遮挡文字）
        anchor.setAnchorType(ClientAnchor.AnchorType.MOVE_AND_RESIZE);

        // 9. 插入图片（不调用 resize()，保留手动配置的尺寸和动态偏移）
        XSSFPicture picture = drawing.createPicture(anchor, pictureIndex);
    }

    /**
     * 设置单元格样式（标题/普通文字）
     */
    private static void setCellStyle(XSSFSheet sheet, XSSFCell cell, boolean isTitle) {
        XSSFCellStyle style = sheet.getWorkbook().createCellStyle();
        XSSFFont font = sheet.getWorkbook().createFont();

        if (isTitle) {
            // 标题样式
            font.setFontName("微软雅黑");
            font.setFontHeightInPoints((short) 16);
            font.setBold(true);
            style.setAlignment(HorizontalAlignment.CENTER);
            style.setVerticalAlignment(VerticalAlignment.CENTER);
        } else {
            // 普通文字样式
            font.setFontName("微软雅黑");
            font.setFontHeightInPoints((short) 12);
            style.setAlignment(HorizontalAlignment.LEFT);
            style.setVerticalAlignment(VerticalAlignment.TOP);
        }

        style.setFont(font);
        cell.setCellStyle(style);
    }
}