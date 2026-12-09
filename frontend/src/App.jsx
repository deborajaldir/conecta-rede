import { useEffect, useState } from 'react';
import './App.css';

const API_URL = 'http://localhost:8080/api/solicitacoes';

const TRANSICOES_PERMITIDAS = {
  RECEBIDA: ['EM_ANALISE', 'REJEITADA'],
  EM_ANALISE: ['APROVADA', 'REJEITADA'],
  APROVADA: ['CONCLUIDA'],
  REJEITADA: [],
  CONCLUIDA: [],
};

const LABELS_STATUS = {
  RECEBIDA: 'Recebida',
  EM_ANALISE: 'Em Análise',
  APROVADA: 'Aprovada',
  REJEITADA: 'Rejeitada',
  CONCLUIDA: 'Concluída',
};

const LABELS_TIPO = {
  RESIDENCIAL: 'Residencial',
  COMERCIAL: 'Comercial',
  INDUSTRIAL: 'Industrial',
  GERACAO_DISTRIBUIDA: 'Geração Distribuída',
};

function normalizarDocumento(doc) {
  return (doc || '').replace(/\D/g, '');
}

function formatarCpfCnpj(valor) {
  const nums = normalizarDocumento(valor).slice(0, 14);
  if (nums.length <= 11) {
    return nums
      .replace(/(\d{3})(\d)/, '$1.$2')
      .replace(/(\d{3})(\d)/, '$1.$2')
      .replace(/(\d{3})(\d{1,2})$/, '$1-$2');
  }
  return nums
    .replace(/^(\d{2})(\d)/, '$1.$2')
    .replace(/^(\d{2})\.(\d{3})(\d)/, '$1.$2.$3')
    .replace(/\.(\d{3})(\d)/, '.$1/$2')
    .replace(/(\d{4})(\d)/, '$1-$2');
}

function validarCpf(cpf) {
  if (cpf.length !== 11 || /^(\d)\1+$/.test(cpf)) return false;

  let soma = 0;
  for (let i = 0; i < 9; i++) {
    soma += parseInt(cpf.charAt(i), 10) * (10 - i);
  }
  let resto = (soma * 10) % 11;
  if (resto === 10 || resto === 11) resto = 0;
  if (resto !== parseInt(cpf.charAt(9), 10)) return false;

  soma = 0;
  for (let i = 0; i < 10; i++) {
    soma += parseInt(cpf.charAt(i), 10) * (11 - i);
  }
  resto = (soma * 10) % 11;
  if (resto === 10 || resto === 11) resto = 0;
  return resto === parseInt(cpf.charAt(10), 10);
}

function validarCnpj(cnpj) {
  if (cnpj.length !== 14 || /^(\d)\1+$/.test(cnpj)) return false;

  const calcularDigito = (base, pesos) => {
    let soma = 0;
    for (let i = 0; i < pesos.length; i++) {
      soma += parseInt(base.charAt(i), 10) * pesos[i];
    }
    const resto = soma % 11;
    return resto < 2 ? 0 : 11 - resto;
  };

  const pesos1 = [5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];
  const pesos2 = [6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2];

  const digito1 = calcularDigito(cnpj.slice(0, 12), pesos1);
  if (digito1 !== parseInt(cnpj.charAt(12), 10)) return false;

  const digito2 = calcularDigito(cnpj.slice(0, 13), pesos2);
  return digito2 === parseInt(cnpj.charAt(13), 10);
}

function validarCpfOuCnpj(doc) {
  const nums = normalizarDocumento(doc);
  if (nums.length === 11) return validarCpf(nums);
  if (nums.length === 14) return validarCnpj(nums);
  return false;
}

function formatarParecerTecnico(texto) {
  if (!texto) return '';
  return texto.replace(
    /aprovada automaticamente/gi,
    'elegível para ligação simplificada (sujeita à validação técnica)'
  );
}

function App() {
  const [perfil, setPerfil] = useState('CLIENTE');
  const [solicitacoes, setSolicitacoes] = useState([]);
  const [selecionadaAnalista, setSelecionadaAnalista] = useState(null);
  const [selecionadaCliente, setSelecionadaCliente] = useState(null);
  const [filtroStatus, setFiltroStatus] = useState('TODOS');
  const [documentoConsulta, setDocumentoConsulta] = useState('');
  const [carregando, setCarregando] = useState(false);
  const [erro, setErro] = useState('');
  const [sucesso, setSucesso] = useState('');

  const [form, setForm] = useState({
    nome: '',
    documento: '',
    email: '',
    localidade: '',
    tipoAcesso: 'RESIDENCIAL',
    potenciaKw: '',
  });

  const carregarSolicitacoes = async (idParaSelecionar = null) => {
    setCarregando(true);
    try {
      const resp = await fetch(API_URL);
      if (!resp.ok) throw new Error('Erro ao carregar solicitações');
      const dados = await resp.json();
      setSolicitacoes(dados);

      if (idParaSelecionar) {
        const atualizada = dados.find((s) => s.id === idParaSelecionar);
        if (atualizada) {
          setSelecionadaAnalista(atualizada);
          setSelecionadaCliente(atualizada);
        }
      } else if (dados.length > 0 && !selecionadaAnalista) {
        setSelecionadaAnalista(dados[0]);
      }
    } catch {
      setErro('Não foi possível conectar à API. Verifique se o back-end está ativo.');
    } finally {
      setCarregando(false);
    }
  };

  useEffect(() => {
    carregarSolicitacoes();
  }, []);

  const trocarPerfil = (novoPerfil) => {
    setPerfil(novoPerfil);
    setErro('');
    setSucesso('');
  };

  const validarFormulario = () => {
    const nomeLimpo = form.nome.trim();
    const docLimpo = normalizarDocumento(form.documento);
    const emailLimpo = form.email.trim();
    const localidadeLimpa = form.localidade.trim();
    const potencia = parseFloat(form.potenciaKw);

    if (!nomeLimpo || nomeLimpo.length < 3) {
      return 'Informe o nome completo ou razão social (mínimo 3 caracteres).';
    }

    if (docLimpo.length !== 11 && docLimpo.length !== 14) {
      return 'O CPF deve ter 11 dígitos e o CNPJ deve ter 14 dígitos.';
    }

    if (!validarCpfOuCnpj(docLimpo)) {
      return docLimpo.length === 11
        ? 'CPF inválido. Verifique os números e os dígitos verificadores.'
        : 'CNPJ inválido. Verifique os números e os dígitos verificadores.';
    }

    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailLimpo || !emailRegex.test(emailLimpo)) {
      return 'Informe um endereço de e-mail válido.';
    }

    if (
      !localidadeLimpa ||
      localidadeLimpa.length < 4 ||
      localidadeLimpa.toLowerCase().includes('selecionar')
    ) {
      return 'Informe uma localidade válida (ex: São José - SC).';
    }

    if (!form.tipoAcesso) {
      return 'Selecione o tipo de acesso à rede.';
    }

    if (Number.isNaN(potencia) || potencia <= 0) {
      return 'Informe uma potência solicitada válida maior que 0 kW.';
    }

    return null;
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setErro('');
    setSucesso('');

    const erroValidacao = validarFormulario();
    if (erroValidacao) {
      setErro(erroValidacao);
      return;
    }

    const payload = {
      solicitante: {
        nome: form.nome.trim(),
        documento: form.documento.trim(),
        email: form.email.trim(),
      },
      localidade: form.localidade.trim(),
      tipoAcesso: form.tipoAcesso,
      potenciaKw: parseFloat(form.potenciaKw),
    };

    try {
      const resp = await fetch(API_URL, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload),
      });

      const data = await resp.json();
      if (!resp.ok) {
        const msg = data.erro || Object.values(data).join(' | ');
        throw new Error(msg);
      }

      const docEnviado = form.documento;
      setSucesso(`Solicitação #${data.id} registrada com sucesso! Acompanhe o andamento abaixo.`);
      setDocumentoConsulta(docEnviado);
      setForm({
        nome: '',
        documento: '',
        email: '',
        localidade: '',
        tipoAcesso: 'RESIDENCIAL',
        potenciaKw: '',
      });
      setSelecionadaCliente(data);
      carregarSolicitacoes(data.id);
    } catch (err) {
      setErro(err.message);
    }
  };

  const atualizarStatus = async (id, novoStatus) => {
    setErro('');
    setSucesso('');
    try {
      const resp = await fetch(`${API_URL}/${id}/status`, {
        method: 'PATCH',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ status: novoStatus }),
      });

      const data = await resp.json();
      if (!resp.ok) {
        throw new Error(data.erro || 'Erro ao atualizar estado');
      }

      setSucesso(`Estado da solicitação #${id} atualizado para "${LABELS_STATUS[novoStatus]}".`);
      carregarSolicitacoes(id);
    } catch (err) {
      setErro(err.message);
    }
  };

  const docNormalizado = normalizarDocumento(documentoConsulta);
  const documentoConsultaCompleto =
    docNormalizado.length === 11 || docNormalizado.length === 14;

  const minhasSolicitacoes = documentoConsultaCompleto
    ? solicitacoes.filter(
        (s) => normalizarDocumento(s.solicitante.documento) === docNormalizado
      )
    : [];

  const solicitacoesFiltradasAnalista =
    filtroStatus === 'TODOS'
      ? solicitacoes
      : solicitacoes.filter((s) => s.status === filtroStatus);

  return (
    <div className="container">
      <header className="header">
        <div>
          <h1>⚡ ConectaRede</h1>
          <p>Gestão de Solicitações de Acesso à Rede Elétrica</p>
        </div>

        <nav className="profile-tabs" aria-label="Seleção de visão">
          <button
            type="button"
            className={`tab-btn ${perfil === 'CLIENTE' ? 'active' : ''}`}
            onClick={() => trocarPerfil('CLIENTE')}
          >
            👤 Área do Cliente
          </button>
          <button
            type="button"
            className={`tab-btn ${perfil === 'ANALISTA' ? 'active' : ''}`}
            onClick={() => trocarPerfil('ANALISTA')}
          >
            🛠️ Área do Analista ({solicitacoes.length})
          </button>
        </nav>
      </header>

      {erro && <div className="alert alert-error">{erro}</div>}
      {sucesso && <div className="alert alert-success">{sucesso}</div>}

      {perfil === 'CLIENTE' ? (
        <div className="grid">
          <section className="card">
            <h2>Nova Solicitação de Acesso</h2>
            <form onSubmit={handleSubmit} className="form" noValidate>
              <label>
                Nome / Razão Social *
                <input
                  type="text"
                  required
                  value={form.nome}
                  onChange={(e) => setForm({ ...form, nome: e.target.value })}
                  placeholder="Ex: Maria Oliveira"
                />
              </label>

              <label>
                CPF ou CNPJ *
                <input
                  type="text"
                  required
                  value={form.documento}
                  onChange={(e) =>
                    setForm({ ...form, documento: formatarCpfCnpj(e.target.value) })
                  }
                  placeholder="Ex: 123.456.789-00"
                />
              </label>

              <label>
                E-mail de Contato *
                <input
                  type="email"
                  required
                  value={form.email}
                  onChange={(e) => setForm({ ...form, email: e.target.value })}
                  placeholder="Ex: maria@email.com"
                />
              </label>

              <label>
                Localidade (Município / UF) *
                <input
                  type="text"
                  required
                  value={form.localidade}
                  onChange={(e) => setForm({ ...form, localidade: e.target.value })}
                  placeholder="Ex: Florianópolis - SC"
                />
              </label>

              <div className="row">
                <label>
                  Tipo de Acesso *
                  <select
                    value={form.tipoAcesso}
                    onChange={(e) => setForm({ ...form, tipoAcesso: e.target.value })}
                  >
                    <option value="RESIDENCIAL">Residencial</option>
                    <option value="COMERCIAL">Comercial</option>
                    <option value="INDUSTRIAL">Industrial</option>
                    <option value="GERACAO_DISTRIBUIDA">Geração Distribuída</option>
                  </select>
                </label>

                <label>
                  Potência (kW) *
                  <input
                    type="number"
                    step="0.1"
                    min="0.1"
                    required
                    value={form.potenciaKw}
                    onChange={(e) => setForm({ ...form, potenciaKw: e.target.value })}
                    placeholder="Ex: 12.5"
                  />
                </label>
              </div>

              <button type="submit" className="btn-primary">
                Enviar Solicitação
              </button>
            </form>
          </section>

          <div className="right-column">
            <section className="card">
              <h2>Acompanhar Minhas Solicitações</h2>
              <p className="subtext mb-1">
                Informe seu CPF ou CNPJ completo para consultar apenas os protocolos vinculados ao seu cadastro.
              </p>

              <div className="search-box">
                <input
                  type="text"
                  value={documentoConsulta}
                  onChange={(e) => {
                    const formatado = formatarCpfCnpj(e.target.value);
                    setDocumentoConsulta(formatado);
                    const norm = normalizarDocumento(formatado);
                    const encontradas =
                      norm.length === 11 || norm.length === 14
                        ? solicitacoes.filter(
                            (s) => normalizarDocumento(s.solicitante.documento) === norm
                          )
                        : [];
                    setSelecionadaCliente(encontradas[0] || null);
                  }}
                  placeholder="Digite o CPF (11 dígitos) ou CNPJ (14 dígitos)"
                />
                {documentoConsulta && (
                  <button
                    type="button"
                    className="btn-clear"
                    onClick={() => {
                      setDocumentoConsulta('');
                      setSelecionadaCliente(null);
                    }}
                  >
                    Limpar
                  </button>
                )}
              </div>

              {!documentoConsultaCompleto ? (
                <div className="empty-state">
                  Digite um CPF (11 dígitos) ou CNPJ (14 dígitos) acima para visualizar seus pedidos.
                </div>
              ) : minhasSolicitacoes.length === 0 ? (
                <div className="empty-state">
                  Nenhuma solicitação encontrada para o documento informado.
                </div>
              ) : (
                <div className="list">
                  {minhasSolicitacoes.map((item) => (
                    <div
                      key={item.id}
                      className={`list-item ${selecionadaCliente?.id === item.id ? 'active' : ''}`}
                      onClick={() => setSelecionadaCliente(item)}
                    >
                      <div>
                        <strong>Protocolo #{item.id} — {LABELS_TIPO[item.tipoAcesso]}</strong>
                        <span className="subtext">
                          {item.potenciaKw} kW • {item.localidade}
                        </span>
                      </div>
                      <span className={`badge status-${item.status}`}>
                        {LABELS_STATUS[item.status]}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </section>

            {selecionadaCliente && documentoConsultaCompleto && (
              <section className="card details-card">
                <div className="details-header">
                  <h2>Detalhes do Protocolo #{selecionadaCliente.id}</h2>
                  <span className={`badge status-${selecionadaCliente.status}`}>
                    {LABELS_STATUS[selecionadaCliente.status]}
                  </span>
                </div>

                <div className="details-grid">
                  <p><strong>Titular:</strong> {selecionadaCliente.solicitante.nome}</p>
                  <p><strong>Documento:</strong> {selecionadaCliente.solicitante.documento}</p>
                  <p><strong>E-mail:</strong> {selecionadaCliente.solicitante.email}</p>
                  <p><strong>Localidade:</strong> {selecionadaCliente.localidade}</p>
                  <p><strong>Modalidade:</strong> {LABELS_TIPO[selecionadaCliente.tipoAcesso]}</p>
                  <p><strong>Potência Solicitada:</strong> {selecionadaCliente.potenciaKw} kW</p>
                </div>

                <div className="rule-box">
                  <strong>Enquadramento Técnico Preliminar:</strong>
                  <p>{formatarParecerTecnico(selecionadaCliente.resultadoRegra)}</p>
                </div>

                <p className="subtext">
                  A análise técnica e aprovação são realizadas pela equipe da concessionária.
                </p>
              </section>
            )}
          </div>
        </div>
      ) : (
        <div className="analyst-layout">
          <section className="card">
            <div className="analyst-header">
              <div>
                <h2>Fila Geral de Solicitações ({solicitacoesFiltradasAnalista.length})</h2>
                <p className="subtext">
                  Visão técnica interna da concessionária para avaliação e controle de estado.
                </p>
              </div>

              <select
                className="status-filter"
                value={filtroStatus}
                onChange={(e) => setFiltroStatus(e.target.value)}
                aria-label="Filtrar por status"
              >
                <option value="TODOS">Todos os Status</option>
                <option value="RECEBIDA">Recebida</option>
                <option value="EM_ANALISE">Em Análise</option>
                <option value="APROVADA">Aprovada</option>
                <option value="REJEITADA">Rejeitada</option>
                <option value="CONCLUIDA">Concluída</option>
              </select>
            </div>

            {carregando ? (
              <p>Carregando...</p>
            ) : solicitacoesFiltradasAnalista.length === 0 ? (
              <div className="empty-state">Nenhuma solicitação neste status.</div>
            ) : (
              <div className="list">
                {solicitacoesFiltradasAnalista.map((item) => (
                  <div
                    key={item.id}
                    className={`list-item ${selecionadaAnalista?.id === item.id ? 'active' : ''}`}
                    onClick={() => setSelecionadaAnalista(item)}
                  >
                    <div>
                      <strong>#{item.id} — {item.solicitante.nome}</strong>
                      <span className="subtext">
                        {item.solicitante.documento} • {LABELS_TIPO[item.tipoAcesso]} • {item.potenciaKw} kW • {item.localidade}
                      </span>
                    </div>
                    <span className={`badge status-${item.status}`}>
                      {LABELS_STATUS[item.status]}
                    </span>
                  </div>
                ))}
              </div>
            )}
          </section>

          {selecionadaAnalista && (
            <section className="card details-card">
              <div className="details-header">
                <h2>Análise Técnica — Solicitação #{selecionadaAnalista.id}</h2>
                <span className={`badge status-${selecionadaAnalista.status}`}>
                  {LABELS_STATUS[selecionadaAnalista.status]}
                </span>
              </div>

              <div className="details-grid">
                <p><strong>Solicitante:</strong> {selecionadaAnalista.solicitante.nome}</p>
                <p><strong>Documento:</strong> {selecionadaAnalista.solicitante.documento}</p>
                <p><strong>E-mail:</strong> {selecionadaAnalista.solicitante.email}</p>
                <p><strong>Localidade:</strong> {selecionadaAnalista.localidade}</p>
                <p><strong>Tipo de Acesso:</strong> {LABELS_TIPO[selecionadaAnalista.tipoAcesso]}</p>
                <p><strong>Potência:</strong> {selecionadaAnalista.potenciaKw} kW</p>
              </div>

              <div className="rule-box">
                <strong>Parecer Técnico de Enquadramento:</strong>
                <p>{formatarParecerTecnico(selecionadaAnalista.resultadoRegra)}</p>
              </div>

              <div className="actions">
                <strong>Próximas Etapas do Fluxo:</strong>
                <div className="action-buttons">
                  {TRANSICOES_PERMITIDAS[selecionadaAnalista.status]?.length > 0 ? (
                    TRANSICOES_PERMITIDAS[selecionadaAnalista.status].map((prox) => (
                      <button
                        key={prox}
                        onClick={() => atualizarStatus(selecionadaAnalista.id, prox)}
                        className={`btn-status btn-${prox}`}
                      >
                        Mover para {LABELS_STATUS[prox]}
                      </button>
                    ))
                  ) : (
                    <span className="subtext">Estado final atingido (nenhuma transição disponível).</span>
                  )}
                </div>
              </div>
            </section>
          )}
        </div>
      )}
    </div>
  );
}

export default App;