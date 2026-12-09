/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {stringUtils} from '@liferay/object-js-components-web';

import {getObjectFieldBusinessTypeLabel} from './getObjectFieldBusinessTypeLabel';

export interface ArrangeOrderRow {
	fixed: boolean;
	id: string;
	label: string;
	system: boolean;
	type: string;
}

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
