/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.related.models.test;

import com.liferay.account.constants.AccountConstants;
import com.liferay.account.model.AccountEntry;
import com.liferay.account.service.AccountEntryLocalService;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.object.constants.ObjectDefinitionConstants;
import com.liferay.object.constants.ObjectEntryFolderConstants;
import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.constants.ObjectRelationshipConstants;
import com.liferay.object.exception.RequiredObjectRelationshipException;
import com.liferay.object.field.builder.TextObjectFieldBuilder;
import com.liferay.object.field.util.ObjectFieldUtil;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectEntry;
import com.liferay.object.related.models.test.util.ObjectEntryTestUtil;
import com.liferay.object.related.models.test.util.ObjectRelationshipTestUtil;
import com.liferay.object.test.util.ObjectDefinitionTestUtil;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.auth.CompanyThreadLocal;
import com.liferay.portal.kernel.security.auth.PrincipalThreadLocal;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.AssertUtils;
import com.liferay.portal.kernel.test.util.CompanyTestUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortletCategoryKeys;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.vulcan.util.LocalizedMapUtil;

import java.io.Serializable;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Marco Leo
 */
@RunWith(Arquillian.class)
public class OneToManyObjectRelatedModelsProviderTest
	extends BaseObjectRelatedModelsProviderTestCase {

	@Test
	public void testObjectRelatedModelsProvider() throws Exception {

		// Get related models with database

		addObjectRelationship(
			objectDefinition1, objectDefinition2,
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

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
				"text", "First Entry"
			).put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		addObjectEntry(
			objectDefinition2,
			HashMapBuilder.<String, Serializable>put(
				"text", "Second Entry"
			).put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		updateObjectEntry(
			objectEntry2.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				"text", "Third Entry"
			).put(
				relationshipObjectField.getName(),
				objectEntry1.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			3, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		// Get related models with localized object field

		Map<String, Serializable> expectedLocalizedValues =
			HashMapBuilder.<String, Serializable>put(
				"localizedLongText_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).put(
				"localizedRichText_i18n",
				HashMapBuilder.put(
					"en_US", RandomTestUtil.randomString()
				).build()
			).put(
				"localizedText_i18n",
				HashMapBuilder.put(
					"en_US", "en_US " + RandomTestUtil.randomString()
				).build()
			).build();

		ObjectEntry objectEntry5 = addObjectEntry(
			objectDefinition2,
			HashMapBuilder.putAll(
				expectedLocalizedValues
			).build());

		ObjectRelationshipTestUtil.addObjectRelationshipMappingTableValues(
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), objectEntry5.getObjectEntryId());

		Map<String, Serializable> actualLocalizedValues =
			objectEntryLocalService.getValues(objectEntry5.getObjectEntryId());

		Assert.assertEquals(
			expectedLocalizedValues.get("localizedLongText_i18n"),
			actualLocalizedValues.get("localizedLongText_i18n"));
		Assert.assertEquals(
			expectedLocalizedValues.get("localizedRichText_i18n"),
			actualLocalizedValues.get("localizedRichText_i18n"));
		Assert.assertEquals(
			expectedLocalizedValues.get("localizedText_i18n"),
			actualLocalizedValues.get("localizedText_i18n"));

		objectRelatedModelsProvider.disassociateRelatedModels(
			TestPropsValues.getUserId(),
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), objectEntry5.getObjectEntryId());

		actualLocalizedValues = objectEntryLocalService.getValues(
			objectEntry5.getObjectEntryId());

		Assert.assertEquals(
			expectedLocalizedValues.get("localizedLongText_i18n"),
			actualLocalizedValues.get("localizedLongText_i18n"));
		Assert.assertEquals(
			expectedLocalizedValues.get("localizedRichText_i18n"),
			actualLocalizedValues.get("localizedRichText_i18n"));
		Assert.assertEquals(
			expectedLocalizedValues.get("localizedText_i18n"),
			actualLocalizedValues.get("localizedText_i18n"));

		objectEntryLocalService.deleteObjectEntry(objectEntry5);

		// Get related models with search

		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), StringUtil.randomString());
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(),
			String.valueOf(objectEntry2.getObjectEntryId()));
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "First ");
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "d Entry");
		ObjectRelationshipTestUtil.assertSearchRelatedModels(
			3, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId(), "Entry");

		updateObjectEntry(
			objectEntry3.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(), 0
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			2, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry1.getObjectEntryId());

		// Get related models with view permission

		setUser(user);

		assertViewPermission(
			objectDefinition2, objectEntry1, objectEntry2.getObjectEntryId());

		objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		setUser(TestPropsValues.getUser());

		// Object relationship deletion type cascade

		ObjectDefinition scopeSiteObjectDefinition =
			objectDefinitionLocalService.addCustomObjectDefinition(
				null, TestPropsValues.getUserId(), 0, null, null, true, false,
				true, false, true, false, false, false, false, null,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				"C" + RandomTestUtil.randomString(), null,
				PortletCategoryKeys.SITE_ADMINISTRATION_CONTENT,
				LocalizedMapUtil.getLocalizedMap(RandomTestUtil.randomString()),
				true, ObjectDefinitionConstants.SCOPE_SITE,
				ObjectDefinitionConstants.STORAGE_TYPE_DEFAULT,
				Collections.emptyList(),
				Arrays.asList(
					ObjectFieldUtil.createObjectField(
						ObjectFieldConstants.BUSINESS_TYPE_TEXT,
						ObjectFieldConstants.DB_TYPE_STRING,
						RandomTestUtil.randomString(), StringUtil.randomId())),
				Collections.emptyList(), new ServiceContext());

		scopeSiteObjectDefinition =
			objectDefinitionLocalService.publishCustomObjectDefinition(
				TestPropsValues.getUserId(),
				scopeSiteObjectDefinition.getObjectDefinitionId());

		addObjectRelationship(
			objectDefinition1, scopeSiteObjectDefinition,
			ObjectRelationshipConstants.DELETION_TYPE_CASCADE,
			ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

		ObjectEntry objectEntry4 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId());

		Group group = GroupTestUtil.addGroup();

		ObjectEntry objectEntry6 = ObjectEntryTestUtil.addObjectEntry(
			group.getGroupId(),
			scopeSiteObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry4.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry4.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry4);

		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry6.getObjectEntryId()));

		ObjectEntry objectEntry7 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry8 = ObjectEntryTestUtil.addObjectEntry(
			group.getGroupId(),
			scopeSiteObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry7.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry8);

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry7.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry8.getObjectEntryId()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry7.getObjectEntryId());

		// Object relationship deletion type disassociate

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_DISASSOCIATE,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry9 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		ObjectEntry objectEntry10 = ObjectEntryTestUtil.addObjectEntry(
			group.getGroupId(),
			scopeSiteObjectDefinition.getObjectDefinitionId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry9.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry9.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry9);

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry10.getObjectEntryId()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry9.getObjectEntryId());

		// Object relationship deletion type prevent

		ObjectRelationshipTestUtil.updateObjectRelationship(
			objectRelationship.getExternalReferenceCode(),
			objectRelationship.getObjectRelationshipId(),
			ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
			objectRelationship.getLabelMap());

		ObjectEntry objectEntry11 = addObjectEntry(
			objectDefinition1, Collections.emptyMap());

		updateObjectEntry(
			objectEntry10.getObjectEntryId(),
			HashMapBuilder.<String, Serializable>put(
				relationshipObjectField.getName(),
				objectEntry11.getObjectEntryId()
			).build());

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry11.getObjectEntryId());

		AssertUtils.assertFailure(
			RequiredObjectRelationshipException.class,
			StringBundler.concat(
				"Object relationship ",
				objectRelationship.getObjectRelationshipId(),
				" does not allow deletes"),
			() -> objectEntryLocalService.deleteObjectEntry(objectEntry11));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			1, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry11.getObjectEntryId());

		objectEntryLocalService.deleteObjectEntry(objectEntry10);

		Assert.assertNotNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry11.getObjectEntryId()));
		Assert.assertNull(
			objectEntryLocalService.fetchObjectEntry(
				objectEntry10.getObjectEntryId()));

		ObjectRelationshipTestUtil.assertGetRelatedModels(
			0, objectRelatedModelsProvider,
			objectRelationship.getObjectRelationshipId(),
			objectEntry11.getObjectEntryId());

		objectRelationshipLocalService.deleteObjectRelationship(
			objectRelationship);

		objectDefinitionLocalService.deleteObjectDefinition(
			scopeSiteObjectDefinition);
	}

	@Test
	public void testObjectUnrelatedModelsProvider() throws Exception {
		_testObjectUnrelatedModelsProvider(CompanyThreadLocal.getCompanyId());

		Company company = CompanyTestUtil.addCompany();

		_testObjectUnrelatedModelsProvider(company.getCompanyId());

		_companyLocalService.deleteCompany(company);
	}

	@Override
	protected String getRelationshipType() {
		return ObjectRelationshipConstants.TYPE_ONE_TO_MANY;
	}

	private AccountEntry _addAccountEntry(long userId) throws Exception {
		return _accountEntryLocalService.addAccountEntry(
			StringPool.BLANK, userId, 0L, RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), null, null, null,
			RandomTestUtil.randomString(),
			AccountConstants.ACCOUNT_ENTRY_TYPE_BUSINESS,
			WorkflowConstants.STATUS_APPROVED,
			ServiceContextTestUtil.getServiceContext());
	}

	private void _testObjectUnrelatedModelsProvider(long companyId)
		throws Exception {

		User user = UserTestUtil.getAdminUser(companyId);

		Assert.assertNotNull(user);

		PermissionChecker originalPermissionChecker =
			PermissionThreadLocal.getPermissionChecker();
		String originalName = PrincipalThreadLocal.getName();

		try (SafeCloseable safeCloseable =
				CompanyThreadLocal.setCompanyIdWithSafeCloseable(companyId)) {

			setUser(user);

			ObjectDefinition objectDefinition =
				ObjectDefinitionTestUtil.publishObjectDefinition(
					Collections.singletonList(
						new TextObjectFieldBuilder(
						).labelMap(
							LocalizedMapUtil.getLocalizedMap(
								RandomTestUtil.randomString())
						).name(
							"text"
						).build()),
					ObjectDefinitionConstants.SCOPE_COMPANY, user.getUserId());

			ObjectDefinition systemObjectDefinition =
				objectDefinitionLocalService.fetchObjectDefinitionByClassName(
					companyId, AccountEntry.class.getName());

			addObjectRelationship(
				objectDefinition, systemObjectDefinition,
				ObjectRelationshipConstants.DELETION_TYPE_PREVENT,
				ObjectRelationshipConstants.TYPE_ONE_TO_MANY);

			AccountEntry accountEntry1 = _addAccountEntry(user.getUserId());
			AccountEntry accountEntry2 = _addAccountEntry(user.getUserId());

			ObjectEntry objectEntry = objectEntryLocalService.addObjectEntry(
				0, user.getUserId(), objectDefinition.getObjectDefinitionId(),
				ObjectEntryFolderConstants.
					PARENT_OBJECT_ENTRY_FOLDER_ID_DEFAULT,
				null, Collections.emptyMap(),
				ServiceContextTestUtil.getServiceContext());

			objectEntryLocalService.
				addOrUpdateExtensionDynamicObjectDefinitionTableValues(
					user.getUserId(), systemObjectDefinition,
					accountEntry1.getAccountEntryId(),
					HashMapBuilder.<String, Serializable>put(
						relationshipObjectField.getName(),
						objectEntry.getObjectEntryId()
					).build(),
					ServiceContextTestUtil.getServiceContext());

			List<ObjectEntry> unrelatedObjectEntries =
				objectRelatedModelsProvider.getUnrelatedModels(
					companyId, 0, systemObjectDefinition,
					objectEntry.getObjectEntryId(),
					objectRelationship.getObjectRelationshipId(), null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(
				unrelatedObjectEntries.toString(), 1,
				unrelatedObjectEntries.size());

			objectEntryLocalService.
				addOrUpdateExtensionDynamicObjectDefinitionTableValues(
					user.getUserId(), systemObjectDefinition,
					accountEntry2.getAccountEntryId(),
					HashMapBuilder.<String, Serializable>put(
						relationshipObjectField.getName(),
						objectEntry.getObjectEntryId()
					).build(),
					ServiceContextTestUtil.getServiceContext());

			unrelatedObjectEntries =
				objectRelatedModelsProvider.getUnrelatedModels(
					companyId, 0, systemObjectDefinition,
					objectEntry.getObjectEntryId(),
					objectRelationship.getObjectRelationshipId(), null,
					QueryUtil.ALL_POS, QueryUtil.ALL_POS);

			Assert.assertEquals(
				unrelatedObjectEntries.toString(), 0,
				unrelatedObjectEntries.size());

			objectRelationshipLocalService.deleteObjectRelationship(
				objectRelationship.getObjectRelationshipId());

			objectDefinitionLocalService.deleteObjectDefinition(
				objectDefinition);

			_accountEntryLocalService.deleteAccountEntry(
				accountEntry1.getAccountEntryId());
			_accountEntryLocalService.deleteAccountEntry(
				accountEntry2.getAccountEntryId());

			_assetEntryLocalService.deleteEntry(
				objectDefinition.getClassName(), objectEntry.getPrimaryKey());
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(
				originalPermissionChecker);
			PrincipalThreadLocal.setName(originalName);
		}
	}

	@Inject
	private AccountEntryLocalService _accountEntryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private CompanyLocalService _companyLocalService;

}