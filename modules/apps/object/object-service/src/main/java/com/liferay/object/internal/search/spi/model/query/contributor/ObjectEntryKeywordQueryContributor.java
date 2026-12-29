/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.object.internal.search.spi.model.query.contributor;

import com.liferay.object.constants.ObjectFieldConstants;
import com.liferay.object.model.ObjectDefinition;
import com.liferay.object.model.ObjectField;
import com.liferay.object.model.ObjectView;
import com.liferay.object.model.ObjectViewColumn;
import com.liferay.object.model.bag.ObjectFieldBag;
import com.liferay.object.service.ObjectFieldLocalService;
import com.liferay.object.service.ObjectViewLocalService;
import com.liferay.osgi.service.tracker.collections.map.ServiceTrackerMap;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.string.CharPool;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.dao.orm.QueryUtil;
import com.liferay.portal.kernel.exception.SystemException;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.search.BooleanClauseOccur;
import com.liferay.portal.kernel.search.BooleanQuery;
import com.liferay.portal.kernel.search.Field;
import com.liferay.portal.kernel.search.MatchQuery;
import com.liferay.portal.kernel.search.NestedQuery;
import com.liferay.portal.kernel.search.ParseException;
import com.liferay.portal.kernel.search.Query;
import com.liferay.portal.kernel.search.QueryConfig;
import com.liferay.portal.kernel.search.SearchContext;
import com.liferay.portal.kernel.search.TermQuery;
import com.liferay.portal.kernel.search.TermRangeQuery;
import com.liferay.portal.kernel.search.TermsQuery;
import com.liferay.portal.kernel.search.WildcardQuery;
import com.liferay.portal.kernel.search.facet.util.RangeParserUtil;
import com.liferay.portal.kernel.search.filter.BooleanFilter;
import com.liferay.portal.kernel.search.filter.TermsFilter;
import com.liferay.portal.kernel.util.ArrayUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.kernel.util.ListUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.search.asset.SearchableAssetClassNamesProvider;
import com.liferay.portal.search.constants.SearchContextAttributes;
import com.liferay.portal.search.localization.SearchLocalizationHelper;
import com.liferay.portal.search.searcher.SearchRequest;
import com.liferay.portal.search.searcher.SearchRequestBuilder;
import com.liferay.portal.search.spi.model.query.contributor.KeywordQueryContributor;
import com.liferay.portal.search.spi.model.query.contributor.helper.KeywordQueryContributorHelper;

import java.io.Serializable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * @author Marco Leo
 * @author Brian Wing Shun Chan
 */
public class ObjectEntryKeywordQueryContributor
	implements KeywordQueryContributor {

	public ObjectEntryKeywordQueryContributor(
		ObjectDefinition objectDefinition,
		ObjectFieldLocalService objectFieldLocalService,
		ObjectViewLocalService objectViewLocalService,
		SearchLocalizationHelper searchLocalizationHelper) {

		_objectDefinition = objectDefinition;
		_objectFieldLocalService = objectFieldLocalService;
		_objectViewLocalService = objectViewLocalService;
		_searchLocalizationHelper = searchLocalizationHelper;

		_searchableAssetClassNamesProvider = null;
		_serviceTrackerMap = null;
	}

	public ObjectEntryKeywordQueryContributor(
		SearchLocalizationHelper searchLocalizationHelper,
		SearchableAssetClassNamesProvider searchableAssetClassNamesProvider,
		ServiceTrackerMap<String, KeywordQueryContributor> serviceTrackerMap) {

		_searchLocalizationHelper = searchLocalizationHelper;
		_searchableAssetClassNamesProvider = searchableAssetClassNamesProvider;
		_serviceTrackerMap = serviceTrackerMap;

		_objectDefinition = null;
		_objectFieldLocalService = null;
		_objectViewLocalService = null;
	}

	@Override
	public void contribute(
		String keywords, BooleanQuery booleanQuery,
		KeywordQueryContributorHelper keywordQueryContributorHelper) {

		if (Validator.isBlank(keywords)) {
			return;
		}

		SearchContext searchContext =
			keywordQueryContributorHelper.getSearchContext();

		boolean quoted = false;

		if (StringUtil.startsWith(keywords, CharPool.QUOTE) &&
			StringUtil.endsWith(keywords, CharPool.QUOTE)) {

			quoted = true;
		}

		if (_objectDefinition == null) {
			try {
				_contributeObjectDefinitions(
					booleanQuery, keywords, quoted, searchContext);
			}
			catch (ParseException parseException) {
				throw new SystemException(parseException);
			}

			return;
		}

		Locale defaultLocale = _getDefaultLocale(
			_objectDefinition, searchContext);

		_addHighlightFieldNames(
			defaultLocale, searchContext.getQueryConfig(), searchContext);

		if (ArrayUtil.contains(
				GetterUtil.getLongValues(
					searchContext.getAttribute(
						_OBJECT_ENTRY_CONTRIBUTED_OBJECT_DEFINITION_IDS)),
				_objectDefinition.getObjectDefinitionId()) &&
			_isClausesShared(searchContext)) {

			return;
		}

		_addTerm(booleanQuery, "extension", StringUtil.toLowerCase(keywords));

		boolean addObjectEntryTitle = true;
		List<ObjectField> objectFields = null;

		if (GetterUtil.getBoolean(
				searchContext.getAttribute("searchByObjectView"))) {

			ObjectView defaultObjectView =
				_objectViewLocalService.fetchDefaultObjectView(
					_objectDefinition.getObjectDefinitionId());

			if (defaultObjectView != null) {
				addObjectEntryTitle = false;

				objectFields = new ArrayList<>();

				for (ObjectViewColumn objectViewColumn :
						defaultObjectView.getObjectViewColumns()) {

					String objectFieldName =
						objectViewColumn.getObjectFieldName();

					if (Objects.equals(objectFieldName, "id")) {
						addObjectEntryTitle = true;
					}

					ObjectField objectField =
						_objectFieldLocalService.fetchObjectField(
							defaultObjectView.getObjectDefinitionId(),
							objectFieldName);

					if (objectField == null) {
						continue;
					}

					objectFields.add(objectField);
				}
			}
		}

		if (objectFields == null) {
			ObjectFieldBag objectFieldBag =
				_objectDefinition.getObjectFieldBag();

			objectFields = objectFieldBag.getNestedIndexedObjectFields();
		}

		if (addObjectEntryTitle || quoted) {
			_addObjectEntryTitleTerms(
				booleanQuery, defaultLocale, keywords, searchContext);
		}

		List<String> tokens = Collections.singletonList(keywords);

		if (!quoted) {
			tokens = _tokenizeKeywords(keywords);
		}

		if (addObjectEntryTitle && !quoted) {
			_addEntryClassPKQuery(booleanQuery, tokens);
			_addObjectEntryTitleWildcardQueries(booleanQuery, tokens);
		}

		try {
			_contributeTextObjectFields(
				booleanQuery, defaultLocale, objectFields, searchContext,
				keywords);

			for (String token : tokens) {
				for (ObjectField objectField : objectFields) {
					if (_isTextField(objectField)) {
						continue;
					}

					_contribute(
						booleanQuery, defaultLocale, objectField.getName(),
						objectField,
						Collections.singletonList(objectField.getName()),
						searchContext, token);
				}
			}
		}
		catch (ParseException parseException) {
			throw new SystemException(parseException);
		}
	}

	private void _addEntryClassPKQuery(
		BooleanQuery booleanQuery, List<String> tokens) {

		List<String> entryClassPKs = ListUtil.filter(
			tokens, Validator::isNumber);

		if (!entryClassPKs.isEmpty()) {
			booleanQuery.add(
				_createTermsQuery(Field.ENTRY_CLASS_PK, entryClassPKs),
				BooleanClauseOccur.SHOULD);
		}
	}

	private void _addFilteredBooleanQuery(
		BooleanQuery booleanQuery, List<String> entryClassNames,
		BooleanQuery filteredBooleanQuery) {

		if (!filteredBooleanQuery.hasClauses()) {
			return;
		}

		BooleanFilter booleanFilter = new BooleanFilter();

		TermsFilter termsFilter = new TermsFilter(Field.ENTRY_CLASS_NAME);

		termsFilter.addValues(entryClassNames.toArray(new String[0]));

		booleanFilter.add(termsFilter, BooleanClauseOccur.MUST);

		filteredBooleanQuery.setPreBooleanFilter(booleanFilter);

		booleanQuery.add(filteredBooleanQuery, BooleanClauseOccur.SHOULD);
	}

	private void _addHighlightFieldNames(
		Locale defaultLocale, QueryConfig queryConfig,
		SearchContext searchContext) {

		queryConfig.addHighlightFieldNames(
			"nestedFieldArray.value_boolean", "nestedFieldArray.value_keyword",
			"nestedFieldArray.value_text");

		for (String localizedNestedFieldName :
				_getLocalizedNestedFieldNames(defaultLocale, searchContext)) {

			queryConfig.addHighlightFieldNames(localizedNestedFieldName);
		}

		if (_isLocalizedObjectEntryTitle(_objectDefinition)) {
			queryConfig.addHighlightFieldNames(
				Field.getLocalizedName(
					searchContext.getLocale(), "objectEntryTitle"));

			if (defaultLocale != null) {
				queryConfig.addHighlightFieldNames(
					Field.getLocalizedName(defaultLocale, "objectEntryTitle"));
			}
		}
		else {
			queryConfig.addHighlightFieldNames("objectEntryTitle");
		}
	}

	private void _addNumericClause(
			String fieldName, BooleanQuery nestedBooleanQuery,
			ObjectField objectField, String token)
		throws ParseException {

		boolean addedRangeQuery = _addRangeQuery(
			nestedBooleanQuery, fieldName, token, objectField.getDBType());

		if (!addedRangeQuery && _isValidInput(token, objectField.getDBType())) {
			nestedBooleanQuery.add(
				new TermQuery(fieldName, token), BooleanClauseOccur.MUST);
		}
	}

	private void _addObjectEntriesQuery(
		BooleanQuery booleanQuery, List<ObjectDefinition> objectDefinitions,
		BooleanQuery objectEntriesBooleanQuery, SearchContext searchContext) {

		List<String> entryClassNames = TransformUtil.transform(
			objectDefinitions, ObjectDefinition::getClassName);

		if (searchContext.isIncludeAttachments() ||
			searchContext.isIncludeDiscussions()) {

			_addFilteredBooleanQuery(
				booleanQuery, entryClassNames, objectEntriesBooleanQuery);

			return;
		}

		BooleanQuery modelBooleanQuery = new BooleanQuery();

		BooleanQuery entryClassNamesBooleanQuery = new BooleanQuery();

		for (String entryClassName : entryClassNames) {
			entryClassNamesBooleanQuery.add(
				new TermQuery(Field.ENTRY_CLASS_NAME, entryClassName),
				BooleanClauseOccur.SHOULD);
		}

		modelBooleanQuery.add(
			entryClassNamesBooleanQuery, BooleanClauseOccur.MUST);
		modelBooleanQuery.add(
			objectEntriesBooleanQuery, BooleanClauseOccur.MUST);

		booleanQuery.add(modelBooleanQuery, BooleanClauseOccur.SHOULD);
	}

	private void _addObjectEntryTitleTerms(
		BooleanQuery booleanQuery, Locale defaultLocale, String keywords,
		SearchContext searchContext) {

		if (defaultLocale != null) {
			_addTerm(
				booleanQuery,
				Field.getLocalizedName(defaultLocale, "objectEntryTitle"),
				keywords);
		}

		if (searchContext.getLocale() != null) {
			_addTerm(
				booleanQuery,
				Field.getLocalizedName(
					searchContext.getLocale(), "objectEntryTitle"),
				keywords);
		}

		_addTerm(booleanQuery, "objectEntryTitle", keywords);
	}

	private void _addObjectEntryTitleWildcardQueries(
		BooleanQuery booleanQuery, List<String> tokens) {

		for (String token : tokens) {
			if (Validator.isBlank(token)) {
				continue;
			}

			booleanQuery.add(
				new WildcardQuery("objectEntryTitle", token + StringPool.STAR),
				BooleanClauseOccur.SHOULD);
		}
	}

	private boolean _addRangeQuery(
			BooleanQuery booleanQuery, String fieldName, String token,
			String type)
		throws ParseException {

		if (Validator.isBlank(token)) {
			return false;
		}

		String[] range = RangeParserUtil.parserRange(token);

		String lowerTerm = range[0];
		String upperTerm = range[1];

		if (!_isValidRange(lowerTerm, type, upperTerm)) {
			return false;
		}

		booleanQuery.add(
			new TermRangeQuery(fieldName, lowerTerm, upperTerm, true, true),
			BooleanClauseOccur.MUST);

		return true;
	}

	private void _addTerm(
		BooleanQuery booleanQuery, String fieldName, String value) {

		if (Validator.isBlank(fieldName) || Validator.isBlank(value)) {
			return;
		}

		try {
			booleanQuery.addTerm(fieldName, value, false);
		}
		catch (ParseException parseException) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Unable to add term for field ", fieldName,
						" and value ", value),
					parseException);
			}
		}
	}

	private void _configureNestedQuery(
		String[] highlightFieldNames, String innerHitsName,
		NestedQuery nestedQuery, SearchContext searchContext) {

		if (ArrayUtil.isEmpty(highlightFieldNames)) {
			return;
		}

		Set<String> configuredInnerHitsNames =
			(Set<String>)searchContext.getAttribute(
				"objectEntryConfiguredInnerHitsNames");

		if (configuredInnerHitsNames == null) {
			configuredInnerHitsNames = new HashSet<>();

			searchContext.setAttribute(
				"objectEntryConfiguredInnerHitsNames",
				(Serializable)configuredInnerHitsNames);
		}

		if (!configuredInnerHitsNames.add(innerHitsName)) {
			return;
		}

		QueryConfig nestedQueryConfig = nestedQuery.getQueryConfig();

		nestedQueryConfig.setHighlightEnabled(true);
		nestedQueryConfig.setHighlightFieldNames(highlightFieldNames);

		QueryConfig queryConfig = searchContext.getQueryConfig();

		nestedQueryConfig.setHighlightFragmentSize(
			queryConfig.getHighlightFragmentSize());
		nestedQueryConfig.setHighlightRequireFieldMatch(
			queryConfig.isHighlightRequireFieldMatch());
		nestedQueryConfig.setHighlightSnippetSize(
			queryConfig.getHighlightSnippetSize());
		nestedQueryConfig.setLocale(queryConfig.getLocale());

		nestedQuery.setInnerHitsEnabled(true);
		nestedQuery.setInnerHitsName(innerHitsName);
	}

	private void _contribute(
			BooleanQuery booleanQuery, Locale defaultLocale,
			String innerHitsName, ObjectField objectField,
			List<String> objectFieldNames, SearchContext searchContext,
			String token)
		throws ParseException {

		if ((objectField == null) || !objectField.isIndexed()) {
			return;
		}

		token = _getToken(objectField.getName(), searchContext, token);

		if (Validator.isNull(token)) {
			return;
		}

		if (_log.isDebugEnabled()) {
			_log.debug(
				StringBundler.concat(
					"Add search term ", token, " for object field ",
					objectField.getName()));
		}

		String[] highlightFieldNames = null;
		BooleanQuery nestedBooleanQuery = new BooleanQuery();
		QueryConfig queryConfig = searchContext.getQueryConfig();

		if (objectField.isIndexedAsKeyword()) {
			String fieldName = "nestedFieldArray.value_keyword";
			String lowerCaseToken = StringUtil.toLowerCase(token);

			nestedBooleanQuery.add(
				new WildcardQuery(fieldName, lowerCaseToken + StringPool.STAR),
				BooleanClauseOccur.MUST);
			nestedBooleanQuery.add(
				new TermQuery(fieldName, lowerCaseToken),
				BooleanClauseOccur.SHOULD);

			queryConfig.addHighlightFieldNames(fieldName);

			highlightFieldNames = new String[] {fieldName};
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE)) {

			BooleanQuery assigneeBooleanQuery = new BooleanQuery();

			String keywordFieldName =
				"nestedFieldArray.value_keyword_lowercase";

			assigneeBooleanQuery.add(
				new TermQuery(keywordFieldName, StringUtil.toLowerCase(token)),
				BooleanClauseOccur.SHOULD);

			String textFieldName = "nestedFieldArray.value_text";

			assigneeBooleanQuery.add(
				new MatchQuery(textFieldName, token),
				BooleanClauseOccur.SHOULD);

			nestedBooleanQuery.add(
				assigneeBooleanQuery, BooleanClauseOccur.MUST);

			queryConfig.addHighlightFieldNames(keywordFieldName, textFieldName);
		}
		else if (objectField.compareBusinessType(
					ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT) ||
				 Objects.equals(
					 objectField.getDBType(),
					 ObjectFieldConstants.DB_TYPE_CLOB) ||
				 Objects.equals(
					 objectField.getDBType(),
					 ObjectFieldConstants.DB_TYPE_STRING)) {

			String[] localizedFieldNames = null;

			if (objectField.isLocalized()) {
				localizedFieldNames = _getLocalizedNestedFieldNames(
					defaultLocale, searchContext);
			}
			else {
				localizedFieldNames =
					_searchLocalizationHelper.getLocalizedFieldNames(
						new String[] {"nestedFieldArray.value"}, searchContext);
			}

			BooleanQuery localizedNestedBooleanQuery = new BooleanQuery();

			for (String localizedFieldName : localizedFieldNames) {
				localizedNestedBooleanQuery.add(
					_createMatchQuery(localizedFieldName, searchContext, token),
					BooleanClauseOccur.SHOULD);

				queryConfig.addHighlightFieldNames(localizedFieldName);
			}

			nestedBooleanQuery.add(
				localizedNestedBooleanQuery, BooleanClauseOccur.MUST);

			highlightFieldNames = localizedFieldNames;
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_BIG_DECIMAL)) {

			_addNumericClause(
				"nestedFieldArray.value_double", nestedBooleanQuery,
				objectField, token);
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_BLOB)) {

			_log.error("Blob type is not indexable");
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_BOOLEAN)) {

			String fieldName = null;

			if (StringUtil.equalsIgnoreCase(token, "false") ||
				StringUtil.equalsIgnoreCase(token, "true")) {

				fieldName = "nestedFieldArray.value_boolean";
			}
			else if (StringUtil.equalsIgnoreCase(token, "no") ||
					 StringUtil.equalsIgnoreCase(token, "yes")) {

				fieldName = "nestedFieldArray.value_keyword";
			}

			if (fieldName != null) {
				nestedBooleanQuery.add(
					new TermQuery(fieldName, StringUtil.toLowerCase(token)),
					BooleanClauseOccur.MUST);

				queryConfig.addHighlightFieldNames(fieldName);
			}
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_DATE)) {

			_addNumericClause(
				"nestedFieldArray.value_date", nestedBooleanQuery, objectField,
				token);
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_DOUBLE)) {

			_addNumericClause(
				"nestedFieldArray.value_double", nestedBooleanQuery,
				objectField, token);
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_INTEGER)) {

			_addNumericClause(
				"nestedFieldArray.value_integer", nestedBooleanQuery,
				objectField, token);
		}
		else if (Objects.equals(
					objectField.getDBType(),
					ObjectFieldConstants.DB_TYPE_LONG)) {

			_addNumericClause(
				"nestedFieldArray.value_long", nestedBooleanQuery, objectField,
				token);
		}

		if (nestedBooleanQuery.hasClauses()) {
			BooleanClauseOccur booleanClauseOccur = BooleanClauseOccur.SHOULD;

			if (searchContext.isAndSearch()) {
				booleanClauseOccur = BooleanClauseOccur.MUST;
			}

			nestedBooleanQuery.add(
				_createTermsQuery(
					"nestedFieldArray.fieldName", objectFieldNames),
				BooleanClauseOccur.MUST);

			NestedQuery nestedQuery = new NestedQuery(
				"nestedFieldArray", nestedBooleanQuery);

			_configureNestedQuery(
				highlightFieldNames, innerHitsName, nestedQuery, searchContext);

			booleanQuery.add(nestedQuery, booleanClauseOccur);
		}
	}

	private void _contributeObjectDefinitions(
			BooleanQuery booleanQuery, String keywords, boolean quoted,
			SearchContext searchContext)
		throws ParseException {

		searchContext.setAttribute(
			_OBJECT_ENTRY_CONTRIBUTED_OBJECT_DEFINITION_IDS, new long[0]);
		searchContext.setAttribute(
			"objectEntryConfiguredInnerHitsNames", new HashSet<String>());

		if (!_isClausesShared(searchContext)) {
			return;
		}

		List<ObjectDefinition> objectDefinitions = _getObjectDefinitions(
			searchContext);

		if (objectDefinitions.isEmpty()) {
			return;
		}

		List<String> tokens = Collections.singletonList(keywords);

		if (!quoted) {
			tokens = _tokenizeKeywords(keywords);
		}

		BooleanQuery objectEntriesBooleanQuery = new BooleanQuery();

		_addEntryClassPKQuery(objectEntriesBooleanQuery, tokens);
		_addTerm(
			objectEntriesBooleanQuery, "extension",
			StringUtil.toLowerCase(keywords));

		_contributeObjectEntryTitle(
			objectEntriesBooleanQuery, keywords, objectDefinitions,
			searchContext);

		if (!quoted) {
			_addObjectEntryTitleWildcardQueries(
				objectEntriesBooleanQuery, tokens);
		}

		_contributeObjectFields(
			objectEntriesBooleanQuery, keywords, objectDefinitions,
			searchContext, tokens);

		_addObjectEntriesQuery(
			booleanQuery, objectDefinitions, objectEntriesBooleanQuery,
			searchContext);

		searchContext.setAttribute(
			_OBJECT_ENTRY_CONTRIBUTED_OBJECT_DEFINITION_IDS,
			TransformUtil.transformToLongArray(
				objectDefinitions, ObjectDefinition::getObjectDefinitionId));
	}

	private void _contributeObjectEntryTitle(
		BooleanQuery booleanQuery, String keywords,
		List<ObjectDefinition> objectDefinitions, SearchContext searchContext) {

		_addObjectEntryTitleTerms(booleanQuery, null, keywords, searchContext);

		Map<Locale, List<String>> entryClassNamesMap = new LinkedHashMap<>();

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			Locale defaultLocale = _getDefaultLocale(
				objectDefinition, searchContext);

			if ((defaultLocale == null) ||
				!_isLocalizedObjectEntryTitle(objectDefinition)) {

				continue;
			}

			List<String> entryClassNames = entryClassNamesMap.computeIfAbsent(
				defaultLocale, key -> new ArrayList<>());

			entryClassNames.add(objectDefinition.getClassName());
		}

		for (Map.Entry<Locale, List<String>> entry :
				entryClassNamesMap.entrySet()) {

			BooleanQuery objectEntryTitleBooleanQuery = new BooleanQuery();

			_addTerm(
				objectEntryTitleBooleanQuery,
				Field.getLocalizedName(entry.getKey(), "objectEntryTitle"),
				keywords);

			_addFilteredBooleanQuery(
				booleanQuery, entry.getValue(), objectEntryTitleBooleanQuery);
		}
	}

	private void _contributeObjectFields(
			BooleanQuery booleanQuery, String keywords,
			List<ObjectDefinition> objectDefinitions,
			SearchContext searchContext, List<String> tokens)
		throws ParseException {

		Map<String, Set<String>> nestedIndexedObjectFieldNamesMap =
			new HashMap<>();
		Map<String, ObjectFieldsGroup> objectFieldsGroupsMap =
			new LinkedHashMap<>();

		for (ObjectDefinition objectDefinition : objectDefinitions) {
			Locale defaultLocale = _getDefaultLocale(
				objectDefinition, searchContext);
			ObjectFieldBag objectFieldBag =
				objectDefinition.getObjectFieldBag();
			Set<String> objectFieldNames = new HashSet<>();

			for (ObjectField objectField :
					objectFieldBag.getNestedIndexedObjectFields()) {

				objectFieldNames.add(objectField.getName());

				ObjectFieldsGroup objectFieldsGroup =
					objectFieldsGroupsMap.computeIfAbsent(
						_getObjectFieldsGroupKey(defaultLocale, objectField),
						key -> new ObjectFieldsGroup(
							defaultLocale, objectField));

				objectFieldsGroup.addObjectFieldName(
					objectDefinition.getClassName(), objectField.getName());
			}

			nestedIndexedObjectFieldNamesMap.put(
				objectDefinition.getClassName(), objectFieldNames);
		}

		for (Map.Entry<String, ObjectFieldsGroup> entry :
				objectFieldsGroupsMap.entrySet()) {

			ObjectFieldsGroup objectFieldsGroup = entry.getValue();

			List<String> objectFieldTokens = tokens;

			if (_isTextField(objectFieldsGroup.getObjectField())) {
				objectFieldTokens = Collections.singletonList(keywords);
			}

			int index = 0;

			for (ObjectFieldNamesBag objectFieldNamesBag :
					objectFieldsGroup.getObjectFieldNamesBags(
						nestedIndexedObjectFieldNamesMap)) {

				String innerHitsName = StringBundler.concat(
					entry.getKey(), StringPool.POUND, index);
				List<String> objectFieldNames =
					objectFieldNamesBag.getObjectFieldNames();
				BooleanQuery objectFieldsBooleanQuery = new BooleanQuery();

				for (String objectFieldToken : objectFieldTokens) {
					_contribute(
						objectFieldsBooleanQuery,
						objectFieldsGroup.getDefaultLocale(), innerHitsName,
						objectFieldsGroup.getObjectField(), objectFieldNames,
						searchContext, objectFieldToken);
				}

				_addFilteredBooleanQuery(
					booleanQuery, objectFieldNamesBag.getEntryClassNames(),
					objectFieldsBooleanQuery);

				index++;
			}
		}
	}

	private void _contributeTextObjectFields(
			BooleanQuery booleanQuery, Locale defaultLocale,
			List<ObjectField> objectFields, SearchContext searchContext,
			String token)
		throws ParseException {

		Map<String, List<ObjectField>> textObjectFieldsMap =
			new LinkedHashMap<>();

		for (ObjectField objectField : objectFields) {
			if (!_isTextField(objectField)) {
				continue;
			}

			List<ObjectField> textObjectFields =
				textObjectFieldsMap.computeIfAbsent(
					_getTextObjectFieldGroupKey(objectField),
					key -> new ArrayList<>());

			textObjectFields.add(objectField);
		}

		for (List<ObjectField> textObjectFields :
				textObjectFieldsMap.values()) {

			ObjectField objectField = textObjectFields.get(0);

			_contribute(
				booleanQuery, defaultLocale, objectField.getName(), objectField,
				TransformUtil.transform(textObjectFields, ObjectField::getName),
				searchContext, token);
		}
	}

	private MatchQuery _createMatchQuery(
		String field, SearchContext searchContext, String value) {

		MatchQuery matchQuery = new MatchQuery(field, value);

		if (searchContext.isAndSearch()) {
			matchQuery.setOperator(MatchQuery.Operator.AND);
		}

		return matchQuery;
	}

	private Query _createTermsQuery(String fieldName, List<String> values) {
		if (values.size() == 1) {
			return new TermQuery(fieldName, values.get(0));
		}

		return new TermsQuery(fieldName, values);
	}

	private Locale _getDefaultLocale(
		ObjectDefinition objectDefinition, SearchContext searchContext) {

		Locale defaultLocale = LocaleUtil.fromLanguageId(
			objectDefinition.getDefaultLanguageId());

		if (Objects.equals(defaultLocale, searchContext.getLocale())) {
			return null;
		}

		return defaultLocale;
	}

	private List<String> _getEntryClassNames(SearchContext searchContext) {
		String[] entryClassNames = searchContext.getEntryClassNames();

		if (ArrayUtil.isNotEmpty(entryClassNames)) {
			return ListUtil.fromArray(entryClassNames);
		}

		if (!_hasSearchRequest(searchContext)) {
			return Collections.emptyList();
		}

		SearchRequestBuilder searchRequestBuilder = new SearchRequestBuilder(
			searchContext);

		SearchRequest searchRequest = searchRequestBuilder.build();

		List<String> modelIndexerClassNames =
			searchRequest.getModelIndexerClassNames();

		if (ListUtil.isNotEmpty(modelIndexerClassNames)) {
			return modelIndexerClassNames;
		}

		return ListUtil.fromArray(
			_searchableAssetClassNamesProvider.getClassNames(
				searchContext.getCompanyId()));
	}

	private String[] _getLocalizedNestedFieldNames(
		Locale defaultLocale, SearchContext searchContext) {

		List<String> fieldNames = new ArrayList<>();

		Locale locale = searchContext.getLocale();

		if (locale != null) {
			fieldNames.add(
				Field.getLocalizedName(locale, "nestedFieldArray.value"));
		}

		if ((defaultLocale != null) &&
			((locale == null) || !locale.equals(defaultLocale))) {

			fieldNames.add(
				Field.getLocalizedName(
					defaultLocale, "nestedFieldArray.value"));
		}

		return fieldNames.toArray(new String[0]);
	}

	private List<ObjectDefinition> _getObjectDefinitions(
		SearchContext searchContext) {

		return TransformUtil.transform(
			_getEntryClassNames(searchContext),
			entryClassName -> {
				ObjectEntryKeywordQueryContributor
					objectEntryKeywordQueryContributor =
						(ObjectEntryKeywordQueryContributor)
							_serviceTrackerMap.getService(entryClassName);

				if (objectEntryKeywordQueryContributor == null) {
					return null;
				}

				return objectEntryKeywordQueryContributor._objectDefinition;
			});
	}

	private String _getObjectFieldsGroupKey(
		Locale defaultLocale, ObjectField objectField) {

		if (objectField.isIndexedAsKeyword()) {
			return "keyword";
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE)) {

			return ObjectFieldConstants.BUSINESS_TYPE_ASSIGNEE;
		}

		if (!_isTextField(objectField)) {
			return objectField.getDBType();
		}

		if (objectField.isLocalized()) {
			return "localizedText#" + defaultLocale;
		}

		return "text";
	}

	private int[] _getStartAndEnd(String keywords) {
		int quoteStart = keywords.indexOf(CharPool.QUOTE);
		int rangeStart = keywords.indexOf(CharPool.OPEN_BRACKET);

		if (quoteStart == QueryUtil.ALL_POS) {
			return new int[] {
				rangeStart,
				keywords.indexOf(CharPool.CLOSE_BRACKET, rangeStart + 1)
			};
		}
		else if (rangeStart == QueryUtil.ALL_POS) {
			return new int[] {
				quoteStart, keywords.indexOf(CharPool.QUOTE, quoteStart + 1)
			};
		}
		else if (quoteStart < rangeStart) {
			return new int[] {
				quoteStart, keywords.indexOf(CharPool.QUOTE, quoteStart + 1)
			};
		}

		return new int[] {
			rangeStart, keywords.indexOf(CharPool.CLOSE_BRACKET, rangeStart + 1)
		};
	}

	private String _getTextObjectFieldGroupKey(ObjectField objectField) {
		return StringBundler.concat(
			objectField.getBusinessType(), StringPool.POUND,
			objectField.getDBType(), StringPool.POUND, objectField.isIndexed(),
			StringPool.POUND, objectField.isIndexedAsKeyword(),
			StringPool.POUND, objectField.isLocalized());
	}

	private String _getToken(
		String fieldName, SearchContext searchContext, String token) {

		if (Validator.isNotNull(token)) {
			return token;
		}

		String value = StringPool.BLANK;

		Serializable serializable = searchContext.getAttribute(fieldName);

		if (serializable != null) {
			Class<?> clazz = serializable.getClass();

			if (clazz.isArray()) {
				value = StringUtil.merge((Object[])serializable);
			}
			else {
				value = GetterUtil.getString(serializable);
			}
		}

		if (!Validator.isBlank(value) &&
			(searchContext.getFacet(fieldName) != null)) {

			return null;
		}

		if (Validator.isBlank(value)) {
			value = searchContext.getKeywords();
		}

		if (Validator.isBlank(value)) {
			return null;
		}

		return value;
	}

	private boolean _hasSearchRequest(SearchContext searchContext) {
		Boolean objectEntrySearchRequestAvailable =
			(Boolean)searchContext.getAttribute(
				_OBJECT_ENTRY_SEARCH_REQUEST_AVAILABLE);

		if (objectEntrySearchRequestAvailable == null) {
			objectEntrySearchRequestAvailable =
				searchContext.getAttribute("search.request") != null;

			searchContext.setAttribute(
				_OBJECT_ENTRY_SEARCH_REQUEST_AVAILABLE,
				objectEntrySearchRequestAvailable);
		}

		return objectEntrySearchRequestAvailable;
	}

	private boolean _isClausesShared(SearchContext searchContext) {
		if (searchContext.isAndSearch() ||
			GetterUtil.getBoolean(
				searchContext.getAttribute(
					SearchContextAttributes.ATTRIBUTE_KEY_LUCENE_SYNTAX)) ||
			GetterUtil.getBoolean(
				searchContext.getAttribute("searchByObjectView"))) {

			return false;
		}

		return true;
	}

	private boolean _isLocalizedObjectEntryTitle(
		ObjectDefinition objectDefinition) {

		ObjectFieldBag objectFieldBag = objectDefinition.getObjectFieldBag();

		ObjectField titleObjectField = objectFieldBag.getObjectField(
			objectDefinition.getTitleObjectFieldId());

		if ((titleObjectField != null) && titleObjectField.isLocalized()) {
			return true;
		}

		return false;
	}

	private boolean _isTextField(ObjectField objectField) {
		if ((objectField == null) || !objectField.isIndexed() ||
			objectField.isIndexedAsKeyword()) {

			return false;
		}

		if (objectField.compareBusinessType(
				ObjectFieldConstants.BUSINESS_TYPE_ATTACHMENT) ||
			Objects.equals(
				objectField.getDBType(), ObjectFieldConstants.DB_TYPE_CLOB) ||
			Objects.equals(
				objectField.getDBType(), ObjectFieldConstants.DB_TYPE_STRING)) {

			return true;
		}

		return false;
	}

	private boolean _isValidInput(String token, String type) {
		if (token == null) {
			return false;
		}

		try {
			if (Objects.equals(type, "BigDecimal") ||
				Objects.equals(type, "Double")) {

				Double.valueOf(token);
			}
			else if (Objects.equals(type, "Date")) {
				Matcher matcher = _pattern.matcher(token);

				if (!matcher.matches()) {
					return false;
				}
			}
			else if (Objects.equals(type, "Integer")) {
				Integer.valueOf(token);
			}
			else if (Objects.equals(type, "Long")) {
				Long.valueOf(token);
			}
			else {
				return false;
			}
		}
		catch (Exception exception) {
			if (_log.isDebugEnabled()) {
				_log.debug(exception);
			}

			return false;
		}

		return true;
	}

	private boolean _isValidRange(
		String lowerTerm, String type, String upperTerm) {

		if (_isValidInput(lowerTerm, type) && _isValidInput(upperTerm, type)) {
			return true;
		}

		return false;
	}

	private String[] _split(String keywords) {
		if (Objects.equals(keywords, StringPool.NULL)) {
			return new String[] {keywords};
		}

		return StringUtil.split(keywords, CharPool.SPACE);
	}

	private void _tokenize(
		int end, String keywords, int start, List<String> tokens) {

		if ((start == QueryUtil.ALL_POS) || (end == QueryUtil.ALL_POS)) {
			keywords = keywords.trim();

			if (!keywords.isEmpty()) {
				_tokenizeBySpace(keywords, tokens);
			}

			return;
		}

		String token = keywords.substring(0, start);

		token = token.trim();

		if (!token.isEmpty()) {
			_tokenizeBySpace(token, tokens);
		}

		token = keywords.substring(start, end + 1);

		token = token.trim();

		if (!token.isEmpty()) {
			if (StringUtil.startsWith(token, CharPool.QUOTE)) {
				token = StringUtil.unquote(token);
			}

			tokens.add(token);
		}

		if ((end + 1) > keywords.length()) {
			return;
		}

		keywords = keywords.substring(end + 1);

		keywords = keywords.trim();

		if (keywords.isEmpty()) {
			return;
		}

		int[] startAndEnd = _getStartAndEnd(keywords);

		_tokenize(startAndEnd[1], keywords, startAndEnd[0], tokens);
	}

	private void _tokenizeBySpace(String keywords, List<String> tokens) {
		String[] keywordTokens = _split(keywords);

		for (String keywordToken : keywordTokens) {
			String token = keywordToken.trim();

			if (token.isEmpty()) {
				continue;
			}

			tokens.add(token);
		}
	}

	private List<String> _tokenizeKeywords(String keywords) {
		keywords = StringUtil.replace(
			keywords, _IDEOGRAPHIC_SPACE, CharPool.SPACE);

		List<String> tokens = new ArrayList<>();

		int[] startAndEnd = _getStartAndEnd(keywords);

		_tokenize(startAndEnd[1], keywords, startAndEnd[0], tokens);

		return tokens;
	}

	private static final char _IDEOGRAPHIC_SPACE = '\u3000';

	private static final String
		_OBJECT_ENTRY_CONTRIBUTED_OBJECT_DEFINITION_IDS =
			"objectEntryContributedObjectDefinitionIds";

	private static final String _OBJECT_ENTRY_SEARCH_REQUEST_AVAILABLE =
		"objectEntrySearchRequestAvailable";

	private static final Log _log = LogFactoryUtil.getLog(
		ObjectEntryKeywordQueryContributor.class);

	private static final Pattern _pattern = Pattern.compile("\\d{14}");

	private final ObjectDefinition _objectDefinition;
	private final ObjectFieldLocalService _objectFieldLocalService;
	private final ObjectViewLocalService _objectViewLocalService;
	private final SearchLocalizationHelper _searchLocalizationHelper;
	private final SearchableAssetClassNamesProvider
		_searchableAssetClassNamesProvider;
	private final ServiceTrackerMap<String, KeywordQueryContributor>
		_serviceTrackerMap;

	private static class ObjectFieldNamesBag {

		public void add(
			String entryClassName, List<String> objectFieldNames,
			Set<String> otherObjectFieldNames) {

			_entryClassNames.add(entryClassName);
			_objectFieldNames.addAll(objectFieldNames);
			_otherObjectFieldNames.addAll(otherObjectFieldNames);
		}

		public List<String> getEntryClassNames() {
			return _entryClassNames;
		}

		public List<String> getObjectFieldNames() {
			return new ArrayList<>(_objectFieldNames);
		}

		public boolean isCompatible(
			List<String> objectFieldNames, Set<String> otherObjectFieldNames) {

			if (Collections.disjoint(
					_objectFieldNames, otherObjectFieldNames) &&
				Collections.disjoint(
					_otherObjectFieldNames, objectFieldNames)) {

				return true;
			}

			return false;
		}

		private final List<String> _entryClassNames = new ArrayList<>();
		private final Set<String> _objectFieldNames = new LinkedHashSet<>();
		private final Set<String> _otherObjectFieldNames = new HashSet<>();

	}

	private static class ObjectFieldsGroup {

		public ObjectFieldsGroup(
			Locale defaultLocale, ObjectField objectField) {

			_defaultLocale = defaultLocale;
			_objectField = objectField;
		}

		public void addObjectFieldName(
			String entryClassName, String objectFieldName) {

			List<String> objectFieldNames =
				_objectFieldNamesMap.computeIfAbsent(
					entryClassName, key -> new ArrayList<>());

			objectFieldNames.add(objectFieldName);
		}

		public Locale getDefaultLocale() {
			return _defaultLocale;
		}

		public ObjectField getObjectField() {
			return _objectField;
		}

		public List<ObjectFieldNamesBag> getObjectFieldNamesBags(
			Map<String, Set<String>> nestedIndexedObjectFieldNamesMap) {

			List<ObjectFieldNamesBag> objectFieldNamesBags = new ArrayList<>();

			for (Map.Entry<String, List<String>> entry :
					_objectFieldNamesMap.entrySet()) {

				Set<String> otherObjectFieldNames = new HashSet<>(
					nestedIndexedObjectFieldNamesMap.get(entry.getKey()));

				otherObjectFieldNames.removeAll(entry.getValue());

				ObjectFieldNamesBag objectFieldNamesBag =
					_getOrAddObjectFieldNamesBag(
						entry.getValue(), objectFieldNamesBags,
						otherObjectFieldNames);

				objectFieldNamesBag.add(
					entry.getKey(), entry.getValue(), otherObjectFieldNames);
			}

			return objectFieldNamesBags;
		}

		private ObjectFieldNamesBag _getOrAddObjectFieldNamesBag(
			List<String> objectFieldNames,
			List<ObjectFieldNamesBag> objectFieldNamesBags,
			Set<String> otherObjectFieldNames) {

			for (ObjectFieldNamesBag objectFieldNamesBag :
					objectFieldNamesBags) {

				if (objectFieldNamesBag.isCompatible(
						objectFieldNames, otherObjectFieldNames)) {

					return objectFieldNamesBag;
				}
			}

			ObjectFieldNamesBag objectFieldNamesBag = new ObjectFieldNamesBag();

			objectFieldNamesBags.add(objectFieldNamesBag);

			return objectFieldNamesBag;
		}

		private final Locale _defaultLocale;
		private final ObjectField _objectField;
		private final Map<String, List<String>> _objectFieldNamesMap =
			new LinkedHashMap<>();

	}

}