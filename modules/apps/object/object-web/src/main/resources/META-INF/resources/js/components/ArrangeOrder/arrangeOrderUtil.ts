/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {stringUtils} from '@liferay/object-js-components-web';

import {getObjectFieldBusinessTypeLabel} from '../../utils/getObjectFieldBusinessTypeLabel';

export interface ArrangeOrderRow {
	fixed: boolean;
	id: string;
	label: string;
	system: boolean;
	type: string;
}

/**
 * Returns the object definition's fields followed by its relationships, as
 * rows for the Arrange Order table. The fields named in
 * `metadataObjectFieldNames` are fixed.
 *
 * Example output:
 *
 * [
 *   {fixed: true, id: 'objectField#51669', label: 'Create Date', system: true, type: 'Date Time'},
 *   {fixed: false, id: 'objectField#51680', label: 'Title', system: false, type: 'Text'},
 *   {fixed: false, id: 'objectRelationship#51702', label: 'Messages', system: false, type: 'Relationship'},
 * ]
 */
export function getArrangeOrderRows(
	metadataObjectFieldNames: string[],
	objectDefinition: ObjectDefinition
): ArrangeOrderRow[] {
	const getLabel = ({
		label,
		name,
	}: {
		label: LocalizedValue<string>;
		name: string;
	}) =>
		stringUtils.getLocalizableLabel({
			fallbackLabel: name,
			fallbackLanguageId: objectDefinition.defaultLanguageId,
			labels: label,
		});

	return [
		...objectDefinition.objectFields.map((objectField) => ({
			fixed: metadataObjectFieldNames.includes(objectField.name),
			id: `objectField#${objectField.id}`,
			label: getLabel(objectField),
			system: objectField.system ?? false,
			type: getObjectFieldBusinessTypeLabel(objectField.businessType),
		})),
		...objectDefinition.objectRelationships.map((objectRelationship) => ({
			fixed: false,
			id: `objectRelationship#${objectRelationship.id}`,
			label: getLabel(objectRelationship),
			system: objectRelationship.system ?? false,
			type: Liferay.Language.get('relationship'),
		})),
	];
}
