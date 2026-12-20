import Link from "next/link";

type AppBreadcrumbProps = {
  tenantName: string;
  title: string;
};

/**
 * Trilha do topo: empresa / tela atual. A tela é o h1 da página. Em telas estreitas quem encurta é o nome da
 * empresa, para a tela atual aparecer sempre inteira.
 */
export function AppBreadcrumb({ tenantName, title }: AppBreadcrumbProps) {
  return (
    <nav aria-label="Trilha de navegação" className="min-w-0">
      <ol className="flex items-center gap-2 text-sm">
        <li className="flex min-w-0">
          <Link
            href="/dashboard"
            title={tenantName}
            className="truncate rounded-sm text-muted-foreground outline-none hover:text-foreground focus-visible:ring-3 focus-visible:ring-ring/50"
          >
            {tenantName}
          </Link>
        </li>
        <li aria-hidden className="text-muted-foreground/60">
          /
        </li>
        <li className="shrink-0">
          <h1 aria-current="page" className="font-medium">
            {title}
          </h1>
        </li>
      </ol>
    </nav>
  );
}
