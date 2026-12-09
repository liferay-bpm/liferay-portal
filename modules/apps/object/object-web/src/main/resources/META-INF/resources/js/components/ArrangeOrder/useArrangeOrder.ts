/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {API} from '@liferay/object-js-components-web';
import {useEffect, useMemo, useState} from 'react';

import {getArrangeOrderRows} from '../../utils/arrangeOrder';

export function useArrangeOrder({
	metadataObjectFieldNames,
	objectDefinitionExternalReferenceCode,
}: {
	metadataObjectFieldNames: string[];
	objectDefinitionExternalReferenceCode: string;
}) {
	const [objectDefinition, setObjectDefinition] =
		useState<ObjectDefinition>();
	const [showFixedFields, setShowFixedFields] = useState(false);

	useEffect(() => {
		API.getObjectDefinitionByExternalReferenceCode(
			objectDefinitionExternalReferenceCode
		).then(setObjectDefinition);
	}, [objectDefinitionExternalReferenceCode]);

	const rows = useMemo(
		() =>
			objectDefinition
				? getArrangeOrderRows(
						metadataObjectFieldNames,
						objectDefinition
					)
				: [],
		[metadataObjectFieldNames, objectDefinition]
	);

	const visibleRows = useMemo(
		() => (showFixedFields ? rows : rows.filter(({fixed}) => !fixed)),
		[rows, showFixedFields]
	);

	return {
		fixedFieldsCount: rows.filter(({fixed}) => fixed).length,
		loading: !objectDefinition,
		setShowFixedFields,
		showFixedFields,
		visibleRows,
	};
}
