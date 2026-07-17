package com.smartapply.analyzer.dto;

/**
 * Represents ONE missing skill, paired with a suggested free resource
 * to learn it. This is what actually answers "yeh missing hai, ab kaha se padhun".
 */
public class SkillGap {

    private String skill;
    private String learnResourceUrl;

    public SkillGap() {
    }

    public SkillGap(String skill, String learnResourceUrl) {
        this.skill = skill;
        this.learnResourceUrl = learnResourceUrl;
    }

    public String getSkill() {
        return skill;
    }

    public void setSkill(String skill) {
        this.skill = skill;
    }

    public String getLearnResourceUrl() {
        return learnResourceUrl;
    }

    public void setLearnResourceUrl(String learnResourceUrl) {
        this.learnResourceUrl = learnResourceUrl;
    }
}
