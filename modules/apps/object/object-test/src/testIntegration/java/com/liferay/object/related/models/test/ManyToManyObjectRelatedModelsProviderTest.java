/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.related.models.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.RequiredObjectRelationshipException;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.related.models.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marco Leo
 */
@RunWith(Arquillian.class)
public class ManyToManyObjectRelatedModelsProviderTest
	extends BaseObjectRelatedModelsProviderTestCase {

	@Test
	public void testObjectRelatedModelsProvider() throws Exception {

		// Get related models

		_testObjectRelatedModelsProvider(objectDefinition1, objectDefinition1);
		_testObjectRelatedModelsProvider(objectDefinition1, objectDefinition2);

		_objectDefinition3 =
			objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, true, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				ObjectDefinitionTestUtil.getRandomName(), null, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_SITE,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.emptyList(), Collections.emptyList(),
				Collections.emptyList(), new ServiceContext());

		ObjectField objectField = objectFieldLocalService.addCustomObjectField(
			null, TestPropsValues.getUserId(), 0,
			_objectDefinition3.getObjectDefinitionId(),
			ObjectFieldConstants.BUSINESS_TYPE_TEXT,
			ObjectFieldConstants.DB_TYPE_STRING, null, false, false, null,
			LocalizedMapUtil.getLocalizedMap("Able"), false, "able", null, null,
			false, false, Collections.emptyList());

		_objectDefinition3.setTitleObjectFieldId(
			objectField.getObjectFieldId());

		_objectDefinition3 =
			objectDefinitionLocalService.updateObjectDefinition(
				_objectDefinition3);

		objectDefinitionLocalService.publishCustomObjectDefinition(
			TestPropsValues.getUserId(),
			_objectDefinition3.getObjectDefinitionId());

		_testObjectRelatedModelsProvider(objectDefinition1, _objectDefinition3);

		// Get unrelated models

		ObjectRelationship objectRelationship =
			objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				_objectDefinition3.getObjectDefinitionId(),
				objectDefinition1.getObjectDefinitionId(), 0,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT, null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY, null);

		ObjectEntry objectEntry1 = addObjectEntry(
			_objectDefinition3, Collections.emptyMap());

		int objectEntriesCount = objectEntryLocalService.getObjectEntriesCount(
			0, objectDefinition1.getObjectDefinitionId());

		List<ObjectEntry> unrelatedObjectEntries =
			objectRelatedModelsProvider.getUnrelatedModels(
				0, 0, objectDefinition1, objectEntry1.getObjectEntryId(),
				objectRelationship.getObjectRelationshipId(), null,
				QueryUtil.ALL_POS, QueryUtil.ALL_POS);

		ObjectEntry objectEntry2 = unrelatedObjectEntries.get(0);

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), objectEntry2.getObjectEntryId());

		Assert.assertEquals(
			unrelatedObjectEntries.toString(), objectEntriesCount,
			unrelatedObjectEntries.size());

		Assert.assertEquals(
			objectEntriesCount - 1,
			objectRelatedModelsProvider.getUnrelatedModelsCount(
				0, 0, objectDefinition1, objectEntry1.getObjectEntryId(),
				objectRelationship.getObjectRelationshipId(), null));
	}

	@Override
	protected String getRelationshipType() {
		return ObjectRelationshipConstants.TYPE_MANY_TO_MANY;
	}

	private void _testObjectRelatedModelsProvider(
			ObjectDefinition objectDefinition1,
			ObjectDefinition objectDefinition2)
		throws Exception {

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			ObjectRelationshipConstants.TYPE_MANY_TO_MANY);

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());
		ObjectEntry objectEntry2 = addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Serializable>put(
				"able", "First Entry"
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), objectEntry2.getObjectEntryId());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		ObjectEntry objectEntry3 = addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Serializable>put(
				"able", "Second Entry"
			).build());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), objectEntry3.getObjectEntryId());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		// Get related models with search

		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			0, objectEntry2.getGroupId(), objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), StringUtil.randomString());
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectEntry2.getGroupId(), objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(),
			String.valueOf(objectEntry2.getObjectEntryId()));
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectEntry2.getGroupId(), objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "First ");
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			2, objectEntry2.getGroupId(), objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), " Entry");

		// View permission

		setUser(user);

		assertViewPermission(
			objectDefinition2, objectEntry1, objectEntry2.getObjectEntryId());

		setUser(TestPropsValues.getUser());

		// Object relationship deletion type cascade

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			objectRelationship.getLabelMap());

		objectEntryLocalService.deleteObjectEntry(objectEntry3);

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry1.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry3.getObjectEntryId()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry1);

		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry1.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry2.getObjectEntryId()));

		// Object relationship deletion type disassociate

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry4 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());
		ObjectEntry objectEntry5 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());
		ObjectEntry objectEntry6 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId(), objectEntry5.getObjectEntryId());
		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId(), objectEntry6.getObjectEntryId());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry4);

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId());

		// Object relationship deletion type prevent

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry7 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId(), objectEntry5.getObjectEntryId());
		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId(), objectEntry6.getObjectEntryId());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId());

		AssertUtils.assertFailure(
			RequiredObjectRelationshipException.class,
			StringBundler.concat(
				"Object relationship ",
				objectRelationship.getObjectRelationshipId(),
				" does not allow deletes"),
			() -> objectEntryLocalService.deleteObjectEntry(objectEntry7));

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry7.getObjectEntryId()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry6);

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId());

		// Reverse object relationship

		ObjectRelationship reverseObjectRelationship =
			objectRelationshipLocalService.fetchReverseObjectRelationship(
				objectRelationship, true);

		objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		Assert.assertNull(
			objectRelationshipLocalService.fetchObjectRelationship(
				reverseObjectRelationship.getObjectRelationshipId()));
	}

	@DeleteAfterTestRun
	private ObjectDefinition _objectDefinition3;

}