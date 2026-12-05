package io.skillia.persistence.entity;

import jakarta.annotation.Nonnull;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.Accessors;

@Getter
@Setter
@Accessors(chain = true)
@AllArgsConstructor
@NoArgsConstructor(force = true)
@Entity
@Table(name = "skill_tag")
public class SkillTag {
    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "skill_tag_id_gen")
    @SequenceGenerator(name = "skill_tag_id_gen", sequenceName = "skill_tag_id_seq", allocationSize = 1, initialValue = 50)
    @Column(name = "id", nullable = false)
    private Long id;

    @Nonnull
    @Column(name = "name", unique = true, nullable = false, length = 70)
    private String name;
}