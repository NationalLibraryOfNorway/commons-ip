/**
 * The contents of this file are subject to the license and copyright
 * detailed in the LICENSE file at the root of the source
 * tree and available online at
 * <p>
 * https://github.com/keeps/commons-ip
 */
package org.roda_project.commons_ip2.model.eark;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;
import org.roda_project.commons_ip2.cli.model.enums.WriteStrategyEnum;
import org.roda_project.commons_ip2.cli.utils.SIPBuilderUtils;
import org.roda_project.commons_ip2.mets_v1_12.beans.AmdSecType;
import org.roda_project.commons_ip2.mets_v1_12.beans.DivType;
import org.roda_project.commons_ip2.mets_v1_12.beans.MdSecType;
import org.roda_project.commons_ip2.mets_v1_12.beans.Mets;
import org.roda_project.commons_ip2.model.IPConstants;
import org.roda_project.commons_ip2.model.IPContentInformationType;
import org.roda_project.commons_ip2.model.IPContentType;
import org.roda_project.commons_ip2.model.IPFile;
import org.roda_project.commons_ip2.model.IPMetadata;
import org.roda_project.commons_ip2.model.IPRepresentation;
import org.roda_project.commons_ip2.model.MetadataType;
import org.roda_project.commons_ip2.model.MetadataType.MetadataTypeEnum;
import org.roda_project.commons_ip2.model.SIP;
import org.roda_project.commons_ip2.model.impl.eark.EARKSIP;
import org.roda_project.commons_ip2.model.impl.eark.out.writers.strategy.WriteStrategy;
import org.roda_project.commons_ip2.utils.METSUtils;
import org.roda_project.commons_ip2.utils.Utils;

/**
 * Representation METS must get a Metadata div (CSIP88) referencing techMD/sourceMD
 * also when the representation has no descriptive or preservation metadata.
 */
public class RepresentationMetadataDivTest {
  private static Path tempFolder;

  @BeforeClass
  public static void setup() throws Exception {
    tempFolder = Files.createTempDirectory("representation-metadata-div-test");
  }

  @AfterClass
  public static void cleanup() throws Exception {
    Utils.deletePath(tempFolder);
  }

  @Test
  public void representationWithOnlyTechnicalAndSourceMetadataGetsMetadataDiv() throws Exception {
    final SIP sip = new EARKSIP("TECH_SOURCE_ONLY_SIP", IPContentType.getMIXED(),
      IPContentInformationType.getMIXED(), "2.1.0");

    final IPRepresentation representation = new IPRepresentation("rep1");
    representation.addFile(new IPFile(Paths.get("src", "test", "resources", "data", "data.txt")));
    representation.addTechnicalMetadata(new IPMetadata(
      new IPFile(Paths.get("src", "test", "resources", "data", "technical.txt")),
      new MetadataType(MetadataTypeEnum.NISOIMG)));
    representation.addSourceMetadata(new IPMetadata(
      new IPFile(Paths.get("src", "test", "resources", "data", "source.txt")),
      new MetadataType(MetadataTypeEnum.MODS)));
    sip.addRepresentation(representation);

    final WriteStrategy writeStrategy = SIPBuilderUtils.getWriteStrategy(WriteStrategyEnum.FOLDER, tempFolder);
    final Path sipPath = sip.build(writeStrategy);

    final Path representationMets = sipPath.resolve(IPConstants.REPRESENTATIONS_FOLDER).resolve("rep1")
      .resolve(IPConstants.METS_FILE);
    assertTrue(Files.exists(representationMets));
    final Mets mets = METSUtils.instantiateMETSFromFile(representationMets);

    final List<DivType> metadataDivs = mets.getStructMap().get(0).getDiv().getDiv().stream()
      .filter(div -> IPConstants.METADATA_WITH_FIRST_LETTER_CAPITAL.equals(div.getLABEL()))
      .collect(Collectors.toList());
    assertEquals(1, metadataDivs.size());

    final AmdSecType amdSec = mets.getAmdSec().get(0);
    assertEquals(1, amdSec.getTechMD().size());
    assertEquals(1, amdSec.getSourceMD().size());

    final Set<String> expectedIds = new HashSet<>();
    expectedIds.add(amdSec.getTechMD().get(0).getID());
    expectedIds.add(amdSec.getSourceMD().get(0).getID());

    final Set<String> admIds = metadataDivs.get(0).getADMID().stream().map(o -> ((MdSecType) o).getID())
      .collect(Collectors.toSet());
    assertEquals(expectedIds, admIds);
  }
}
