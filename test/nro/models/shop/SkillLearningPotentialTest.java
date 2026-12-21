package nro.models.shop;

import nro.models.player.Player;
import nro.models.player_system.Template.ItemTemplate;
import nro.models.player_system.Template.SkillTemplate;
import nro.models.server.Manager;
import nro.models.skill.NClass;
import nro.models.skill.Skill;

public class SkillLearningPotentialTest {

    public static void main(String[] args) {
        for (int i = 0; i < 3; i++) {
            Manager.NCLASS.add(new NClass());
        }
        SkillTemplate template = new SkillTemplate();
        template.id = Skill.THAI_DUONG_HA_SAN;
        Skill firstLevel = new Skill();
        firstLevel.point = 1;
        firstLevel.powRequire = 60000;
        template.skillss.add(firstLevel);
        Skill secondLevel = new Skill();
        secondLevel.point = 2;
        secondLevel.powRequire = 60_000_000_000L;
        template.skillss.add(secondLevel);
        Manager.NCLASS.get(0).skillTemplatess.add(template);
        for (short id = 0; id <= 116; id++) {
            Manager.ITEM_TEMPLATES.add(new ItemTemplate(id, (byte) 12, (byte) 0,
                    id == 115 ? "Thái Dương Hạ San 1" : id == 116 ? "Thái Dương Hạ San 2" : "Item",
                    "", (short) 0, (short) -1, true, 0));
        }

        Player player = new Player();
        player.LearnSkill.ItemTemplateSkillId = 115;
        player.LearnSkill.Potential = ShopService.skillPotentialCost(115, 1);
        if (player.LearnSkill.Potential != 60000) {
            throw new AssertionError("Wrong skill cost");
        }

        player.nPoint.tiemNang = 59999;
        if (ShopService.gI().confirmSkillLearning(player) || player.LearnSkill.Time != -1
                || player.nPoint.tiemNang != 59999) {
            throw new AssertionError("Allowed learning without enough potential");
        }

        player.nPoint.tiemNang = 60000;
        player.LearnSkill.Potential = 1;
        if (ShopService.gI().confirmSkillLearning(player) || player.LearnSkill.Time != -1
                || player.nPoint.tiemNang != 60000) {
            throw new AssertionError("Accepted an incorrect quoted cost");
        }

        player.LearnSkill.Potential = 60000;
        if (!ShopService.gI().confirmSkillLearning(player) || player.LearnSkill.Time <= System.currentTimeMillis()
                || player.nPoint.tiemNang != 0) {
            throw new AssertionError("Failed to charge and start learning");
        }
        if (ShopService.gI().confirmSkillLearning(player) || player.nPoint.tiemNang != 0) {
            throw new AssertionError("Accepted confirmation twice");
        }

        Player highLevel = new Player();
        highLevel.LearnSkill.ItemTemplateSkillId = 116;
        highLevel.LearnSkill.Potential = ShopService.skillPotentialCost(116, 2);
        if (highLevel.LearnSkill.Potential != 60_000_000_000L) {
            throw new AssertionError("High-level skill cost overflowed");
        }
        highLevel.nPoint.tiemNang = highLevel.LearnSkill.Potential - 1;
        if (ShopService.gI().confirmSkillLearning(highLevel) || highLevel.LearnSkill.Time != -1) {
            throw new AssertionError("Allowed expensive skill without enough potential");
        }
        highLevel.nPoint.tiemNang++;
        if (!ShopService.gI().confirmSkillLearning(highLevel) || highLevel.nPoint.tiemNang != 0) {
            throw new AssertionError("Failed to charge expensive skill");
        }
        System.out.println("PASS SkillLearningPotentialTest");
    }
}
