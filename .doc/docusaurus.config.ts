import {themes as prismThemes} from 'prism-react-renderer';
import type {Config} from '@docusaurus/types';
import type * as Preset from '@docusaurus/preset-classic';

const repository = 'https://github.com/jonasmarquesdev/vaultra-crm-platform';

const config: Config = {
  title: 'Vaultra CRM',
  tagline: 'Regras de negócio e documentação técnica',
  favicon: 'vaultra-simbolo.svg',

  // Endereço usado no canonical e no sitemap. A Vercel informa o domínio de produção do projeto no build; fora dela,
  // vale o endereço do "npm start".
  url: process.env.VERCEL_PROJECT_PRODUCTION_URL
    ? `https://${process.env.VERCEL_PROJECT_PRODUCTION_URL}`
    : 'http://localhost:3001',
  baseUrl: '/',

  // Link quebrado derruba o build: com a documentação crescendo, é assim que renomear uma página não passa batido.
  onBrokenLinks: 'throw',
  onBrokenAnchors: 'throw',

  i18n: {
    defaultLocale: 'pt-BR',
    locales: ['pt-BR'],
  },

  // Os logos ficam em identidade-visual/logos (o README e o frontend também os usam); daqui saem favicon e navbar.
  staticDirectories: ['identidade-visual/logos'],

  markdown: {
    // .md é CommonMark puro (sem JSX); use .mdx só quando a página precisar de componentes React.
    format: 'detect',
    mermaid: true,
    hooks: {
      onBrokenMarkdownLinks: 'throw',
      onBrokenMarkdownImages: 'throw',
    },
  },

  themes: [
    '@docusaurus/theme-mermaid',
    [
      '@easyops-cn/docusaurus-search-local',
      {
        hashed: true,
        language: ['pt', 'en'],
        indexBlog: false,
        docsRouteBasePath: '/',
        highlightSearchTermsOnTargetPage: true,
      },
    ],
  ],

  presets: [
    [
      'classic',
      {
        docs: {
          // Só documentação: as páginas ficam na raiz do site, sem o prefixo /docs.
          routeBasePath: '/',
          sidebarPath: './sidebars.ts',
          editUrl: `${repository}/edit/development/.doc/`,
          showLastUpdateTime: true,
        },
        blog: false,
        theme: {
          customCss: './src/css/custom.css',
        },
      } satisfies Preset.Options,
    ],
  ],

  themeConfig: {
    colorMode: {
      respectPrefersColorScheme: true,
    },
    navbar: {
      title: 'Docs',
      logo: {
        alt: 'Vaultra',
        src: 'vaultra-logo.svg',
        srcDark: 'vaultra-logo-negativo.svg',
      },
      items: [
        {type: 'doc', docId: 'regras-de-negocio/visao-geral', label: 'Regras de negócio', position: 'left'},
        {type: 'doc', docId: 'tecnico/arquitetura', label: 'Técnico', position: 'left'},
        {type: 'doc', docId: 'identidade-visual', label: 'Identidade visual', position: 'left'},
        {href: repository, label: 'GitHub', position: 'right'},
      ],
    },
    footer: {
      style: 'dark',
      copyright: 'Vaultra CRM by <a href="https://github.com/jonasmarquesdev">jonasmarquesdev</a>',
    },
    prism: {
      theme: prismThemes.github,
      darkTheme: prismThemes.dracula,
      additionalLanguages: ['java', 'sql', 'bash', 'json', 'yaml'],
    },
    mermaid: {
      theme: {light: 'neutral', dark: 'dark'},
    },
  } satisfies Preset.ThemeConfig,
};

export default config;
