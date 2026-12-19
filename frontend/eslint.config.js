// @ts-check
const eslint = require('@eslint/js');
const { defineConfig } = require('eslint/config');
const tseslint = require('typescript-eslint');
const angular = require('angular-eslint');
const prettierConfig = require('eslint-config-prettier');

// Regla local: prohíbe los imports relativos de directorio padre ("../"). La convención
// del proyecto usa aliases de ruta (@app/, @comp/, @env/ del tsconfig.json "paths") para
// los imports cruzados entre directorios, y "./" para el propio directorio (ver AGENTS.md).
// Es sintáctica: mira el specifier del import, no la ruta resuelta.
const noRelativeParentImports = {
  meta: {
    type: 'problem',
    docs: {
      description:
        'Prohibir imports relativos de directorio padre ("../"); usar aliases (@app/, @comp/, @env/) o "./".',
    },
    schema: [],
    messages: {
      noRelativeParent:
        'Import relativo de directorio padre "{{src}}": usa un alias (@app/, @comp/, @env/) o un import "./" al propio directorio.',
    },
  },
  create(context) {
    function check(source) {
      if (source && typeof source.value === 'string' && source.value.startsWith('../')) {
        context.report({
          node: source,
          messageId: 'noRelativeParent',
          data: { src: source.value },
        });
      }
    }
    return {
      ImportDeclaration: (node) => check(node.source),
      ExportNamedDeclaration: (node) => check(node.source),
      ExportAllDeclaration: (node) => check(node.source),
    };
  },
};

module.exports = defineConfig([
  {
    files: ['**/*.ts'],
    extends: [
      eslint.configs.recommended,
      tseslint.configs.recommended,
      tseslint.configs.stylistic,
      angular.configs.tsRecommended,
    ],
    processor: angular.processInlineTemplates,
    plugins: {
      local: {
        rules: {
          'no-relative-parent-imports': noRelativeParentImports,
        },
      },
    },
    rules: {
      'local/no-relative-parent-imports': 'error',
      '@angular-eslint/directive-selector': [
        'error',
        {
          type: 'attribute',
          prefix: 'app',
          style: 'camelCase',
        },
      ],
      '@angular-eslint/component-selector': [
        'error',
        {
          type: 'element',
          prefix: 'app',
          style: 'kebab-case',
        },
      ],
    },
  },
  {
    files: ['**/*.html'],
    extends: [angular.configs.templateRecommended, angular.configs.templateAccessibility],
    rules: {},
  },
  // Debe ir al final: desactiva las reglas de estilo de ESLint que entran en
  // conflicto con Prettier (Prettier pasa a ser el único formateador).
  prettierConfig,
]);
