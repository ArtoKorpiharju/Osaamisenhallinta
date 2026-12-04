package com.osaamisenhallinta.competency;

import static org.assertj.core.api.Assertions.assertThat;

import com.osaamisenhallinta.qualification.Qualification;
import com.osaamisenhallinta.testsupport.AbstractRepositoryTest;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
class CompetencyRepositoryTest extends AbstractRepositoryTest {

  @Autowired private CompetencyRepository competencyRepository;

  @Autowired private TestEntityManager entityManager;

  private final Long nonExistingCompetencyId = 999L;

  @Test
  void isUsedByQualification_ShouldReturnTrueIfCompetencyIsInUse() {
    Competency competency =
        new Competency("TEST Fire Safety Training", CompetencyType.TRAINING, 12);
    Qualification qualification = new Qualification("TEST Warehouse Operator", Set.of(competency));

    entityManager.persist(competency);
    entityManager.persist(qualification);
    entityManager.flush();
    entityManager.clear();

    boolean result = competencyRepository.isUsedByQualification(competency.getId());

    assertThat(result).isTrue();
  }

  @Test
  void isUsedByQualification_ShouldReturnTrueIfCompetencyIsUsedByMultipleQualifications() {
    Competency competency =
        new Competency("TEST Fire Safety Training", CompetencyType.TRAINING, 12);
    Qualification firstQualification =
        new Qualification("TEST Warehouse Operator", Set.of(competency));
    Qualification secondQualification =
        new Qualification("TEST Shift Supervisor", Set.of(competency));

    entityManager.persist(competency);
    entityManager.persist(firstQualification);
    entityManager.persist(secondQualification);
    entityManager.flush();
    entityManager.clear();

    boolean result = competencyRepository.isUsedByQualification(competency.getId());

    assertThat(result).isTrue();
  }

  @Test
  void isUsedByQualification_ShouldReturnFalseIfCompetencyNotInUse() {
    Competency competency =
        new Competency("TEST Fire Safety Training", CompetencyType.TRAINING, 12);

    entityManager.persist(competency);
    entityManager.flush();
    entityManager.clear();

    boolean result = competencyRepository.isUsedByQualification(competency.getId());

    assertThat(result).isFalse();
  }

  @Test
  void isUsedByQualification_ShouldReturnFalseWhenOnlyOtherCompetenciesAreInUse() {
    Competency usedCompetency =
        new Competency("TEST Fire Safety Training", CompetencyType.TRAINING, 12);
    Competency unusedCompetency =
        new Competency("TEST Forklift License", CompetencyType.LICENSE, 24);
    Qualification qualification =
        new Qualification("TEST Warehouse Operator", Set.of(usedCompetency));

    entityManager.persist(usedCompetency);
    entityManager.persist(unusedCompetency);
    entityManager.persist(qualification);
    entityManager.flush();
    entityManager.clear();

    boolean result = competencyRepository.isUsedByQualification(unusedCompetency.getId());

    assertThat(result).isFalse();
  }

  @Test
  void isUsedByQualification_ShouldReturnFalseIfCompetencyDoesNotExist() {
    boolean result = competencyRepository.isUsedByQualification(nonExistingCompetencyId);

    assertThat(result).isFalse();
  }
}
