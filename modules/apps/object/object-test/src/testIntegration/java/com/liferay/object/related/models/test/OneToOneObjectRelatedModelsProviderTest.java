/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.related.models.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.ObjectEntryValuesException;
import com.liferay.object.exception.RequiredObjectRelationshipException;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.related.models.test.util.ObjectRelationshipTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.FeatureFlag;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;

import org.junit.Assert;
import org.junit.Ignore;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marco Leo
 */
@RunWith(Arquillian.class)
public class OneToOneObjectRelatedModelsProviderTest
	extends BaseObjectRelatedModelsProviderTestCase {

	@Ignore
	@Override
	@Test
	public void testDeleteObjectEntry() {
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testObjectRelatedModelsProvider() throws Exception {

		// Get related models with database

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());
		ObjectEntry objectEntry2 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		ObjectEntry objectEntry3 = addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		AssertUtils.assertFailure(
			ObjectEntryValuesException.OneToOneConstraintViolation.class,
			String.format(
				"One to one constraint violation for %s.%s with value %s",
				relationshipObjectField.getDBTableName(),
				relationshipObjectField.getDBColumnName(),
				objectEntry1.getObjectEntryId()),
			() -> addObjectEntry(
				objectDefinition2,
				HashMapBuilder.<String, Serializable>put(
					relationshipObjectField.getName(),
					objectEntry1.getObjectEntryId()
				).build()));
		AssertUtils.assertFailure(
			ObjectEntryValuesException.OneToOneConstraintViolation.class,
			String.format(
				"One to one constraint violation for %s.%s with value %s",
				relationshipObjectField.getDBTableName(),
				relationshipObjectField.getDBColumnName(),
				objectEntry1.getObjectEntryId()),
			() -> updateObjectEntry(
				objectEntry2.getObjectEntryId(),
				HashMapBuilder.<String, Serializable>put(
					relationshipObjectField.getName(),
					objectEntry1.getObjectEntryId()
				).build()));

		updateObjectEntry(
			objectEntry3.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				"text", "First Entry"
			).put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		// Get related models with search

		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), StringUtil.randomString());
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "Entry");
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "First ");
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(),
			String.valueOf(objectEntry3.getObjectEntryId()));

		updateObjectEntry(
			objectEntry3.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(), 0
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		// Object relationship deletion type cascade

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectEntry objectEntry4 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry5 = addRelatedObjectEntry(
			objectDefinition2, objectEntry4,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		objectRelatedModelsProvider.deleteRelatedModel(
			TestPropsValues.getUserId(), 0,
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId(),
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE);

		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry5.getObjectEntryId()));

		// Object relationship deletion type disassociate

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectEntry objectEntry6 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry7 = addRelatedObjectEntry(
			objectDefinition2, objectEntry6,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		objectRelatedModelsProvider.deleteRelatedModel(
			TestPropsValues.getUserId(), 0,
			objectRelationship.getObjectRelationshipId(),
			objectEntry6.getObjectEntryId(),
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE);

		Assert.assertEquals(
			0,
			MapUtil.getLong(
				objectEntryLocalService.getValues(
					objectEntry7.getObjectEntryId()),
				relationshipObjectField.getName()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry6.getObjectEntryId());

		// Object relationship deletion type prevent

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectEntry objectEntry8 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		addRelatedObjectEntry(
			objectDefinition2, objectEntry8,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		AssertUtils.assertFailure(
			RequiredObjectRelationshipException.class,
			StringBundler.concat(
				"Object relationship ",
				objectRelationship.getObjectRelationshipId(),
				" does not allow deletes"),
			() -> objectRelatedModelsProvider.deleteRelatedModel(
				TestPropsValues.getUserId(), 0,
				objectRelationship.getObjectRelationshipId(),
				objectEntry8.getObjectEntryId(),
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testObjectUnrelatedModelsProvider() throws Exception {
		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			ObjectRelationshipConstants.TYPE_ONE_TO_ONE);

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry2 = addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectEntry objectEntry3 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());

		Assert.assertEquals(
			SetUtil.fromList(Collections.singletonList(objectEntry3)),
			SetUtil.fromList(
				objectRelatedModelsProvider.getUnrelatedModels(
					0, 0, objectDefinition1, objectEntry1.getObjectEntryId(),
					objectRelationship.getObjectRelationshipId(), null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)));

		updateObjectEntry(
			objectEntry2.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(), 0
			).build());

		Assert.assertEquals(
			SetUtil.fromList(Arrays.asList(objectEntry2, objectEntry3)),
			SetUtil.fromList(
				objectRelatedModelsProvider.getUnrelatedModels(
					0, 0, objectDefinition1, objectEntry1.getObjectEntryId(),
					objectRelationship.getObjectRelationshipId(), null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS)));
	}

	@Override
	protected String getRelationshipType() {
		return ObjectRelationshipConstants.TYPE_ONE_TO_ONE;
	}

}