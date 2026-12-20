# Chỉnh tiềm năng và sức mạnh khi đánh quái

Các ví dụ dưới đây dùng EXP x1 theo `server.expserver=1` trong `Config.properties`.

## Chỉnh ở đâu?

| Muốn thay đổi | Chỗ chỉnh | Tác dụng |
| --- | --- | --- |
| Điểm của một loại quái | Cột `percent_tiem_nang` trong bảng `mob_template` | Áp dụng cho mọi bản đồ có loại quái đó. Ví dụ giảm từ 10 xuống 5 sẽ giảm một nửa điểm cơ bản. Đặt 0 để tắt thưởng. |
| Cấp của quái tại một bãi | Cột `mobs` trong bảng `map_template` | Mỗi vị trí có dạng `[id quái, cấp, HP, x, y]`. Cấp này cũng được dùng trong chiến đấu. |
| Mốc nhân vật từ 15 tỷ | `POWER_FROM_LEVEL_14` trong [MobExperience.java](src/nro/models/mob/MobExperience.java) | Mỗi phần tử là mức sức mạnh bắt đầu của một cấp, theo thứ tự tăng dần. |
| Tỷ lệ khi lệch cấp | `WEAKER_MOB_PERCENT` và `STRONGER_MOB_PERCENT` trong [MobExperience.java](src/nro/models/mob/MobExperience.java) | Vị trí 0 là ngang cấp, vị trí 1 là lệch một cấp, tiếp tục tương tự. |

Để xem tỷ lệ hiện tại, chạy truy vấn chỉ đọc sau trên cơ sở dữ liệu của server.

```sql
SELECT id, name, percent_tiem_nang
FROM mob_template
ORDER BY id;
```

Sau khi chỉnh, khởi động lại bằng `run.bat` để biên dịch mã nguồn và nạp dữ liệu mới.

## Cách tính một đòn

1. [Mob.java](src/nro/models/mob/Mob.java) lấy sát thương thực tế nhân với tỷ lệ của loại quái. Khủng long đang là 50%, Heo rừng 25%, Nappa và Xên 10%. Đòn không gây sát thương, quái có tỷ lệ 0 hoặc nhân vật đã chạm trần đều nhận 0. Với đòn hợp lệ, điểm cơ bản tối thiểu là 1. Mộc nhân, Bù nhìn ma quái và quái luyện tập Tây Karin chỉ cho 1 điểm cơ bản.
2. [NPoint.java](src/nro/models/player/NPoint.java) áp dụng trang bị, bùa, bản đồ, cờ, EXP server và hệ số đệ tử như trước.
3. Áp dụng bảng chênh lệch dưới đây. Nếu người đánh cao hơn quái từ 6 cấp, mỗi đòn có thưởng nhận đúng 1 điểm nhân hệ số EXP server, kể cả khi có bùa. Nếu sư phụ cao hơn quái từ 6 cấp, phần sư phụ nhận từ đệ tử cũng bằng mức này. Các trường hợp khác tính phần chia từ một nửa thưởng của đệ tử, có xét cấp của sư phụ. Khi hợp thể chỉ sư phụ nhận điểm.
4. Sau các mốc giảm từ 20 tỷ, mức thưởng dương tối thiểu bằng hệ số EXP hiện tại cho cả sư phụ và đệ tử. Ví dụ ở x2, mức +1 thành +2 sức mạnh và +2 tiềm năng. Nếu chỉ còn thiếu 1 điểm đến trần thì chỉ cộng 1. Đòn trượt và phần chia bằng 0 vẫn là 0.

**Doanh Trại (53–62) và Bản Đồ Kho Báu (135–138)** so cấp danh hiệu của người đánh hoặc đệ tử với cấp gốc của quái. Đòn trượt nhận 0. Nếu người đánh cao hơn quái từ 6 cấp, điểm cơ bản là 1. Các trường hợp khác cộng 0,05% HP tối đa của quái vào sát thương, lấy phần nguyên rồi chia cho `1,25 + phần nguyên(|chênh lệch cấp| / 2)`. Lấy phần nguyên, tối thiểu 1. Cả hai phó bản đều bỏ qua tỷ lệ của loại quái và cấp quy đổi theo độ khó.

Doanh Trại và Kho Báu đều nhân điểm ×2 một lần, sau đó áp dụng EXP server và hệ số ×2 cho đệ tử. Sư phụ nhận một nửa điểm của đệ tử trước giảm theo mốc sức mạnh, không xét lại cấp sư phụ. Mỗi bên vẫn chịu giới hạn sức mạnh riêng. Giữ số nguyên 64 bit để tránh tràn điểm khi thưởng lớn.

| Độ lệch | Ngang | 1 | 2 | 3 | 4 | 5 | Từ 6 |
| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: |
| Nhân vật mạnh hơn | 100% | 60% | 30% | 10% | 3% | 1% | 1 × EXP server |
| Quái mạnh hơn | 100% | 100% | 80% | 60% | 40% | 25% | 25% |

## Mốc để chọn bãi

Đến dưới 15 tỷ dùng cấp hiện có trong `Service.getCurrLevel`. Từ 15 tỷ, cấp tính thưởng tách riêng khỏi danh hiệu hiển thị.

| Sức mạnh bắt đầu | Cấp tính thưởng | Quái ngang cấp trên bản đồ thường |
| ---: | ---: | --- |
| 15 triệu | 9 | Nappa |
| 150 triệu | 10 | Thằn lằn xanh |
| 1,5 tỷ | 11 | Xên con cấp 1 |
| 5 tỷ | 12 | Xên con cấp 2 |
| 10 tỷ | 13 | Xên con cấp 3 |
| 15 tỷ | 14 | Xên con cấp 4 |
| 18 tỷ | 15 | Xên con cấp 5 |
| 20 tỷ | 16 | Xên con cấp 6 |
| 25 tỷ | 17 | Xên con cấp 7 |
| 30 tỷ | 18 | Xên con cấp 8 |
| 35 tỷ | 19 | Tai tím ở Cold |
| 40 tỷ | 20 | Abo ở Cold |
| 50 tỷ | 21 | Kado ở Cold |
| 55 tỷ | 22 | Da xanh ở Cold |

Quái trên Hành tinh Ngục Tù tính ít nhất cấp 20. Ở Con đường rắn độc và Khí gas hủy diệt, lấy cấp cao hơn giữa cấp quái và `11 + phần nguyên(độ khó / 10)`. Ví dụ độ khó 110 tương ứng ít nhất cấp 22.

**Ví dụ với nhân vật 20 tỷ.** Cùng gây 100.000 sát thương thực, không có thưởng phụ, EXP x1 và đã mở giới hạn tiếp theo. Xên con cấp 1 thấp hơn 5 cấp nên nhận `100.000 × 10% × 1% × 80% = 80` điểm mỗi loại. Xên con cấp 6 ngang cấp nên nhận `100.000 × 10% × 100% × 80% = 8.000` điểm mỗi loại.

Xên con cấp 6 có 450.000 HP. Khi đánh một mình, bốn đòn đầu mỗi đòn làm mất 100.000 HP, đòn cuối chỉ làm mất 50.000 HP. Tổng cộng nhận `4 × 8.000 + 4.000 = 36.000` sức mạnh và cùng lượng tiềm năng.
