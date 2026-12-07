/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.related.models.test;

import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.RequiredObjectRelationshipException;
import com.liferay.object.field.builder.LongTextObjectFieldBuilder;
import com.liferay.object.field.builder.RichTextObjectFieldBuilder;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectRelationship;
import com.liferay.object.related.models.ObjectRelatedModelsProvider;
import com.liferay.object.related.models.ObjectRelatedModelsProviderRegistry;
import com.liferay.object.related.models.test.util.ObjectEntryTestUtil;
import com.liferay.object.related.models.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.service.ObjectDefinitionLocalService;
import com.liferay.object.service.ObjectEntryLocalService;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectRelationshipLocalService;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Marco Leo
 */
public abstract class BaseObjectRelatedModelsProviderTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@BeforeClass
	public static void setUpClass() throws Exception {
		_originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		_role = RoleLocalServiceUtil.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.USER);
		user = UserTestUtil.addUser();
	}

	@Before
	public void setUp() throws Exception {
		objectDefinition1 = ObjectDefinitionTestUtil.publishObjectDefinition();
		objectDefinition2 = ObjectDefinitionTestUtil.publishObjectDefinition(
			Arrays.asList(
				new LongTextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"localizedLongText"
				).localized(
					true
				).build(),
				new RichTextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"localizedRichText"
				).localized(
					true
				).build(),
				new TextObjectFieldBuilder(
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"localizedText"
				).localized(
					true
				).build(),
				new TextObjectFieldBuilder(
				).indexed(
					true
				).labelMap(
					RandomTestUtil.randomLocaleStringMap()
				).name(
					"text"
				).build()));

		setUser(TestPropsValues.getUser());
	}

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(_originalPermissionChecker);
	}

	@Test
	public void testDeleteObjectEntry() throws Exception {
		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition();
		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry2 = addRelatedObjectEntry(
			objectDefinition2, objectEntry1, getRelationshipType());
		ObjectEntry objectEntry3 = addRelatedObjectEntry(
			objectDefinition2, objectEntry1, getRelationshipType());

		addObjectRelationship(
			objectDefinition2, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry2.getObjectEntryId(), objectEntry3.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry1);

		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry1.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry2.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry3.getObjectEntryId()));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testMoveObjectEntryToTrash() throws Exception {
		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), StringUtil.randomId())),
				ObjectDefinitionConstants.SCOPE_SITE);
		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), StringUtil.randomId())),
				ObjectDefinitionConstants.SCOPE_SITE);
		ObjectDefinition objectDefinition3 =
			ObjectDefinitionTestUtil.publishObjectDefinition(
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), StringUtil.randomId())),
				ObjectDefinitionConstants.SCOPE_SITE);

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry2 = addRelatedObjectEntry(
			objectDefinition2, objectEntry1, getRelationshipType());

		addObjectRelationship(
			objectDefinition2, objectDefinition3,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry3 = addRelatedObjectEntry(
			objectDefinition3, objectEntry2, getRelationshipType());

		objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), objectEntry1,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry1);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry2);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry3);

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry4 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry5 = addRelatedObjectEntry(
			objectDefinition2, objectEntry4, getRelationshipType());

		addObjectRelationship(
			objectDefinition1, objectDefinition3,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry6 = addRelatedObjectEntry(
			objectDefinition3, objectEntry4, getRelationshipType());

		addObjectRelationship(
			objectDefinition2, objectDefinition3,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry5.getObjectEntryId(), objectEntry6.getObjectEntryId());

		objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), objectEntry4,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry4);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry5);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry6);

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry7 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());

		ObjectEntry objectEntry8 = addRelatedObjectEntry(
			objectDefinition3, objectEntry7, getRelationshipType());

		objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), objectEntry7,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry7);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry8);

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry9 = addObjectEntry(
			objectDefinition2, Collections.emptyMap());

		addRelatedObjectEntry(
			objectDefinition3, objectEntry9, getRelationshipType());

		AssertUtils.assertFailure(
			RequiredObjectRelationshipException.class,
			StringBundler.concat(
				"Object relationship ",
				objectRelationship.getObjectRelationshipId(),
				" does not allow deletes"),
			() -> objectEntryLocalService.moveObjectEntryToTrash(
				TestPropsValues.getUserId(), objectEntry9,
				ServiceContextTestUtil.getServiceContext()));
	}

	@FeatureFlag("LPD-108620")
	@Test
	public void testRestoreObjectEntryFromTrash() throws Exception {
		ObjectDefinition objectDefinition1 =
			ObjectDefinitionTestUtil.publishObjectDefinition();
		ObjectDefinition objectDefinition2 =
			ObjectDefinitionTestUtil.publishObjectDefinition();
		ObjectDefinition objectDefinition3 =
			ObjectDefinitionTestUtil.publishObjectDefinition();

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry1 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry2 = addRelatedObjectEntry(
			objectDefinition2, objectEntry1, getRelationshipType());

		addObjectRelationship(
			objectDefinition1, objectDefinition3,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectEntry objectEntry3 = addRelatedObjectEntry(
			objectDefinition3, objectEntry1, getRelationshipType());

		addObjectRelationship(
			objectDefinition2, objectDefinition3,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			getRelationshipType());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry2.getObjectEntryId(), objectEntry3.getObjectEntryId());

		objectEntry1 = objectEntryLocalService.moveObjectEntryToTrash(
			TestPropsValues.getUserId(), objectEntry1,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry1);

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry2);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_IN_TRASH, objectEntry3);

		objectEntryLocalService.restoreObjectEntryFromTrash(
			TestPropsValues.getUserId(), objectEntry1,
			ServiceContextTestUtil.getServiceContext());

		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry1);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry2);
		_assertObjectEntryStatus(
			WorkflowConstants.STATUS_APPROVED, objectEntry3);
	}

	protected ObjectEntry addObjectEntry(
			ObjectDefinition objectDefinition, Map<String, Serializable> values)
		throws Exception {

		long groupId = 0;

		if (ObjectDefinitionConstants.SCOPE_SITE.equals(
				objectDefinition.getScope())) {

			groupId = TestPropsValues.getGroupId();
		}

		return ObjectEntryTestUtil.addObjectEntry(
			groupId, objectDefinition.getObjectDefinitionId(), values);
	}

	protected void addObjectRelationship(
			ObjectDefinition objectDefinition1,
			ObjectDefinition objectDefinition2, String deletionType,
			String relationshipType)
		throws Exception {

		objectRelationship =
			objectRelationshipLocalService.addObjectRelationship(
				null, TestPropsValues.getUserId(),
				objectDefinition1.getObjectDefinitionId(),
				objectDefinition2.getObjectDefinitionId(), 0, deletionType,
				null, false,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				StringUtil.randomId(), false, relationshipType, null);

		if (!StringUtil.equals(
				relationshipType,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY)) {

			relationshipObjectField = objectFieldLocalService.getObjectField(
				objectRelationship.getObjectFieldId2());
		}

		objectRelatedModelsProvider =
			_objectRelatedModelsProviderRegistry.getObjectRelatedModelsProvider(
				objectDefinition2.getClassName(),
				objectDefinition2.getCompanyId(), relationshipType);
	}

	protected ObjectEntry addRelatedObjectEntry(
			ObjectDefinition objectDefinition, ObjectEntry objectEntry,
			String relationshipType)
		throws Exception {

		if (StringUtil.equals(
				relationshipType,
				ObjectRelationshipConstants.TYPE_MANY_TO_MANY)) {

			ObjectEntry relatedObjectEntry = addObjectEntry(
				objectDefinition, Collections.emptyMap());

			ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
				objectRelationship.getObjectRelationshipId(),
				objectEntry.getObjectEntryId(),
				relatedObjectEntry.getObjectEntryId());

			return relatedObjectEntry;
		}

		return addObjectEntry(
			objectDefinition,
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry.getObjectEntryId()
			).build());
	}

	protected void assertViewPermission(
			ObjectDefinition objectDefinition, ObjectEntry parentObjectEntry,
			long primKey)
		throws Exception {

		_assertViewPermission(
			2, objectDefinition, parentObjectEntry,
			TestPropsValues.getCompanyId(), ResourceConstants.SCOPE_COMPANY);
		_assertViewPermission(
			1, objectDefinition, parentObjectEntry, primKey,
			ResourceConstants.SCOPE_INDIVIDUAL);
	}

	protected abstract String getRelationshipType();

	protected void setUser(User user) {
		PermissionThreadLocal.setPermissionChecker(
			PermissionCheckerFactoryUtil.create(user));

		PrincipalThreadLocal.setName(user.getUserId());
	}

	protected ObjectEntry updateObjectEntry(
			long objectEntryId, Map<String, Serializable> values)
		throws Exception {

		ObjectEntry objectEntry = objectEntryLocalService.getObjectEntry(
			objectEntryId);

		return objectEntryLocalService.updateObjectEntry(
			TestPropsValues.getUserId(), objectEntry.getObjectEntryId(),
			objectEntry.getObjectEntryFolderId(), values,
			ServiceContextTestUtil.getServiceContext());
	}

	protected static User user;

	@DeleteAfterTestRun
	protected ObjectDefinition objectDefinition1;

	@DeleteAfterTestRun
	protected ObjectDefinition objectDefinition2;

	@Inject
	protected ObjectDefinitionLocalService objectDefinitionLocalService;

	@Inject
	protected ObjectEntryLocalService objectEntryLocalService;

	@Inject
	protected ObjectFieldLocalService objectFieldLocalService;

	protected ObjectRelatedModelsProvider<ObjectEntry>
		objectRelatedModelsProvider;
	protected ObjectRelationship objectRelationship;

	@Inject
	protected ObjectRelationshipLocalService objectRelationshipLocalService;

	protected ObjectField relationshipObjectField;

	private void _assertObjectEntryStatus(
			int expectedStatus, ObjectEntry objectEntry)
		throws Exception {

		objectEntry = objectEntryLocalService.getObjectEntry(
			objectEntry.getObjectEntryId());

		Assert.assertEquals(expectedStatus, objectEntry.getStatus());
	}

	private void _assertViewPermission(
			int expectedRelatedModelsCount, ObjectDefinition objectDefinition,
			ObjectEntry parentObjectEntry, long primKey, int scope)
		throws Exception {

		Assert.assertEquals(
			0,
			objectRelatedModelsProvider.getRelatedModelsCount(
				0, objectRelationship.getObjectRelationshipId(), null,
				parentObjectEntry.getObjectEntryId(), null));

		_resourcePermissionLocalService.setResourcePermissions(
			TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
			scope, String.valueOf(primKey), _role.getRoleId(),
			new String[] {ActionKeys.VIEW});

		Assert.assertEquals(
			expectedRelatedModelsCount,
			objectRelatedModelsProvider.getRelatedModelsCount(
				0, objectRelationship.getObjectRelationshipId(), null,
				parentObjectEntry.getObjectEntryId(), null));

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(), objectDefinition.getClassName(),
			scope, String.valueOf(primKey), _role.getRoleId(), ActionKeys.VIEW);
	}

	private static PermissionChecker _originalPermissionChecker;
	private static Role _role;

	@Inject
	private ObjectRelatedModelsProviderRegistry
		_objectRelatedModelsProviderRegistry;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

}