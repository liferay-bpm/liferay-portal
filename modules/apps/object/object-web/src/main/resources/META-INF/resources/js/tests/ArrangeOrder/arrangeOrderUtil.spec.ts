/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {getArrangeOrderRows} from '../../components/ArrangeOrder/arrangeOrderUtil';

describe('getArrangeOrderRows', () => {
	it('lists the fields before the relationships and fixes the metadata fields only', () => {
		const rows = getArrangeOrderRows(['createDate'], {
			defaultLanguageId: 'en_US',
			objectFields: [
				{
					businessType: 'Text',
					id: 1,
					label: {en_US: 'Title'},
					name: 'title',
					system: false,
				},
				{
					businessType: 'DateTime',
					id: 2,
					label: {},
					name: 'createDate',
					system: true,
				},
			],
			objectRelationships: [
				{
					id: 3,
					label: {en_US: 'Messages'},
					name: 'createDate',
					system: false,
				},
			],
		} as unknown as ObjectDefinition);

		expect(rows).toEqual([
			{
				fixed: false,
				id: 'objectField#1',
				label: 'Title',
				system: false,
				type: 'text',
			},
			{
				fixed: true,
				id: 'objectField#2',
				label: 'createDate',
				system: true,
				type: 'date-time',
			},
			{
				fixed: false,
				id: 'objectRelationship#3',
				label: 'Messages',
				system: false,
				type: 'relationship',
			},
		]);
	});
});
