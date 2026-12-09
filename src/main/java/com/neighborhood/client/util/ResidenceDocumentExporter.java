package com.neighborhood.client.util;

import java.awt.Desktop;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

public class ResidenceDocumentExporter {

    /**
     * Xuất phiếu xác nhận Tạm trú / Tạm vắng:
     * @param exportAsWord true = xuất tệp .doc mở bằng Word; false = xuất tệp .html tự bật hộp thoại Lưu PDF
     */
    public static File exportCertificate(File targetFile, boolean exportAsWord,
                                         String regId, String householdId, String regType,
                                         String fullName, String cccd, String dob,
                                         String fromDate, String toDate, String address,
                                         String reason, String status) throws Exception {
        String title = "TAM_TRU".equals(regType)
                ? "GIẤY XÁC NHẬN ĐĂNG KÝ TẠM TRÚ"
                : "GIẤY XÁC NHẬN KHAI BÁO TẠM VẮNG";
        String statusText = "APPROVED".equals(status) ? "ĐÃ ĐƯỢC TỔ DÂN PHỐ XÁC NHẬN"
                : ("REJECTED".equals(status) ? "TỪ CHỐI XÁC NHẬN" : "ĐANG CHỜ XÁC NHẬN");

        LocalDate today = LocalDate.now();
        String autoPrintScript = exportAsWord ? "" : "<script>window.onload = function(){ window.print(); };</script>";

        String html = """
                <!DOCTYPE html>
                <html lang="vi">
                <head>
                <meta charset="UTF-8">
                <title>%s</title>
                <style>
                    body { font-family: 'Times New Roman', serif; font-size: 14pt; line-height: 1.6; margin: 40px 55px; color: #000; }
                    .header-table { width: 100%%; border-collapse: collapse; margin-bottom: 20px; }
                    .header-table td { vertical-align: top; text-align: center; }
                    .bold { font-weight: bold; }
                    .title { text-align: center; font-size: 16pt; font-weight: bold; margin: 22px 0 6px 0; }
                    .sub-title { text-align: center; font-style: italic; margin-bottom: 20px; }
                    .field { margin: 8px 0; }
                    .sign-table { width: 100%%; margin-top: 38px; text-align: center; }
                    .stamp { border: 2px solid #073e23; color: #073e23; display: inline-block; padding: 6px 14px; font-weight: bold; margin-top: 10px; }
                </style>
                %s
                </head>
                <body>
                    <table class="header-table">
                        <tr>
                            <td style="width: 45%%;">
                                UBND PHƯỜNG LÊ LỢI<br>
                                <span class="bold">BAN ĐIỀU HÀNH TỔ DÂN PHỐ SỐ 3</span><br>
                                <span>Số: %s/GXN-TDP3</span>
                            </td>
                            <td style="width: 55%%;">
                                <span class="bold">CỘNG HÒA XÃ HỘI CHỦ NGHĨA VIỆT NAM</span><br>
                                <span class="bold" style="text-decoration: underline;">Độc lập - Tự do - Hạnh phúc</span><br>
                                <i>Đà Nẵng, ngày %02d tháng %02d năm %d</i>
                            </td>
                        </tr>
                    </table>

                    <div class="title">%s</div>
                    <div class="sub-title">(Trích xuất từ Hệ thống Quản lý Cư trú Tổ Dân Phố Số 3)</div>

                    <div class="field"><b>1. Họ và tên công dân:</b> %s</div>
                    <div class="field"><b>2. Ngày, tháng, năm sinh:</b> %s      <b>Số CCCD:</b> %s</div>
                    <div class="field"><b>3. Thuộc hộ khẩu mã số:</b> %s</div>
                    <div class="field"><b>4. Địa chỉ %s:</b> %s</div>
                    <div class="field"><b>5. Thời hạn đăng ký:</b> Từ ngày <b>%s</b> đến ngày <b>%s</b></div>
                    <div class="field"><b>6. Lý do khai báo:</b> %s</div>
                    <div class="field"><b>7. Trạng thái hồ sơ:</b> <span class="stamp">%s</span></div>

                    <table class="sign-table">
                        <tr>
                            <td style="width: 50%%;">
                                <b>NGƯỜI KHAI BÁO</b><br>
                                <i>(Ký, ghi rõ họ tên)</i><br><br><br><br>
                                <b>%s</b>
                            </td>
                            <td style="width: 50%%;">
                                <b>XÁC NHẬN CỦA TỔ TRƯỞNG TỔ DÂN PHỐ</b><br>
                                <i>(Ký tên và đóng dấu xác nhận)</i><br><br><br><br>
                                <b>Ban Điều Hành Tổ Dân Phố Số 3</b>
                            </td>
                        </tr>
                    </table>
                </body>
                </html>
                """.formatted(
                title, autoPrintScript,
                regId, today.getDayOfMonth(), today.getMonthValue(), today.getYear(),
                title, fullName, dob, cccd, householdId,
                "TAM_TRU".equals(regType) ? "đăng ký tạm trú" : "nơi đến tạm vắng",
                address, fromDate, toDate, reason, statusText, fullName
        );

        try (Writer writer = new OutputStreamWriter(new FileOutputStream(targetFile), StandardCharsets.UTF_8)) {
            writer.write(html);
        }
        if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().open(targetFile);
        }
        return targetFile;
    }
}
